"""COCOMO 81 (Boehm, 1981): basic and intermediate models.

The book (Chapter 10, "COCOMO") introduces COCOMO as an early, LOC-based model,
points to the standard references, and warns that it inherits every weakness of
LOC/SLOC sizing and fits poorly with object-oriented development. The book does
not print the equations, so this module uses the standard published COCOMO 81
coefficients and the 15 intermediate cost drivers.

Basic:         E = a * KLOC^b               (person-months)
Intermediate:  E = a_i * KLOC^b * EAF        EAF = product of the cost-driver multipliers
Schedule:      D = c * E^d                  (calendar months);  staff = E / D
"""

from __future__ import annotations

from dataclasses import dataclass, field
from math import prod

from estimate._io import InputError

MODES = ("organic", "semi-detached", "embedded")

# mode: (a_basic, b, c, d, a_intermediate)
COEFFICIENTS: dict[str, tuple[float, float, float, float, float]] = {
    "organic": (2.4, 1.05, 2.5, 0.38, 3.2),
    "semi-detached": (3.0, 1.12, 2.5, 0.35, 3.0),
    "embedded": (3.6, 1.20, 2.5, 0.32, 2.8),
}

RATINGS = ("VL", "L", "N", "H", "VH", "XH")

# Intermediate COCOMO effort multipliers by rating (None = rating not defined).
COST_DRIVERS: dict[str, tuple[str, tuple[float | None, ...]]] = {
    # Product attributes
    "RELY": ("Required software reliability", (0.75, 0.88, 1.00, 1.15, 1.40, None)),
    "DATA": ("Size of application database", (None, 0.94, 1.00, 1.08, 1.16, None)),
    "CPLX": ("Complexity of the product", (0.70, 0.85, 1.00, 1.15, 1.30, 1.65)),
    # Hardware attributes
    "TIME": ("Run-time performance constraints", (None, None, 1.00, 1.11, 1.30, 1.66)),
    "STOR": ("Memory constraints", (None, None, 1.00, 1.06, 1.21, 1.56)),
    "VIRT": ("Volatility of the virtual machine environment", (None, 0.87, 1.00, 1.15, 1.30, None)),
    "TURN": ("Required turnabout time", (None, 0.87, 1.00, 1.07, 1.15, None)),
    # Personnel attributes
    "ACAP": ("Analyst capability", (1.46, 1.19, 1.00, 0.86, 0.71, None)),
    "AEXP": ("Applications experience", (1.29, 1.13, 1.00, 0.91, 0.82, None)),
    "PCAP": ("Software engineer capability", (1.42, 1.17, 1.00, 0.86, 0.70, None)),
    "VEXP": ("Virtual machine experience", (1.21, 1.10, 1.00, 0.90, None, None)),
    "LEXP": ("Programming language experience", (1.14, 1.07, 1.00, 0.95, None, None)),
    # Project attributes
    "MODP": ("Application of software engineering methods", (1.24, 1.10, 1.00, 0.91, 0.82, None)),
    "TOOL": ("Use of software tools", (1.24, 1.10, 1.00, 0.91, 0.83, None)),
    "SCED": ("Required development schedule", (1.23, 1.08, 1.00, 1.04, 1.10, None)),
}


@dataclass
class CocomoResult:
    model: str
    mode: str
    kloc: float
    effort_pm: float
    duration_months: float
    eaf: float = 1.0
    multipliers: dict[str, float] = field(default_factory=dict)

    @property
    def staff(self) -> float:
        return self.effort_pm / self.duration_months if self.duration_months else 0.0


def multiplier(driver: str, rating: str) -> float:
    driver, rating = driver.upper(), rating.upper()
    if driver not in COST_DRIVERS:
        raise InputError(f"unknown cost driver {driver!r}; known: {', '.join(COST_DRIVERS)}")
    if rating not in RATINGS:
        raise InputError(f"unknown rating {rating!r}; use one of {', '.join(RATINGS)}")
    value = COST_DRIVERS[driver][1][RATINGS.index(rating)]
    if value is None:
        raise InputError(f"{driver} has no {rating} rating in COCOMO 81")
    return value


def basic(kloc: float, mode: str = "organic") -> CocomoResult:
    a, b, c, d, _ = _coeffs(mode, kloc)
    effort = a * kloc**b
    return CocomoResult("basic", mode, kloc, effort, c * effort**d)


def intermediate(kloc: float, mode: str = "organic", drivers: dict[str, str] | None = None) -> CocomoResult:
    _, b, c, d, ai = _coeffs(mode, kloc)
    mults = {k.upper(): multiplier(k, v) for k, v in (drivers or {}).items()}
    eaf = prod(mults.values()) if mults else 1.0
    effort = ai * kloc**b * eaf
    return CocomoResult("intermediate", mode, kloc, effort, c * effort**d, eaf, mults)


def _coeffs(mode: str, kloc: float) -> tuple[float, float, float, float, float]:
    if mode not in COEFFICIENTS:
        raise InputError(f"mode must be one of {', '.join(MODES)}")
    if kloc <= 0:
        raise InputError("KLOC must be positive")
    return COEFFICIENTS[mode]
