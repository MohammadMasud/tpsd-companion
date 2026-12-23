"""
Small quantum circuits that go with Chapter 16, "Get ready for Quantum Computing".

  superposition()  Hadamard gate: one qubit, "0 and 1 at the same time"
  bell_state()     entanglement: two qubits whose measurements always agree
  ghz(n)           entanglement across n qubits
  deutsch(oracle)  first quantum speed-up: constant vs balanced in ONE query
  grover_2q(mark)  search 4 items in ONE step (a classical search needs up to 3 guesses)

Everything runs on the local Aer simulator. No account or cloud needed.

    python src/circuits.py
"""
from qiskit import QuantumCircuit, transpile
from qiskit.quantum_info import Statevector
from qiskit_aer import AerSimulator

_SIM = AerSimulator()


def run(qc, shots=2000, seed=None):
    """Execute a circuit on the local simulator and return measurement counts."""
    compiled = transpile(qc, _SIM)
    return _SIM.run(compiled, shots=shots, seed_simulator=seed).result().get_counts()


def probabilities(qc):
    """Exact outcome probabilities (no sampling), from the state vector."""
    unmeasured = qc.remove_final_measurements(inplace=False)
    probs = Statevector.from_instruction(unmeasured).probabilities_dict()
    # drop floating-point dust such as 1e-33 so results read cleanly
    return {k: v for k, v in probs.items() if v > 1e-12}


# ---------------------------------------------------------------------------
def superposition(n_qubits=1):
    """H on every qubit: each of the 2**n outcomes is equally likely."""
    qc = QuantumCircuit(n_qubits, n_qubits)
    qc.h(range(n_qubits))
    qc.measure(range(n_qubits), range(n_qubits))
    return qc


def bell_state():
    """|Φ+> = (|00> + |11>)/√2. Measure one qubit and you know the other."""
    qc = QuantumCircuit(2, 2)
    qc.h(0)        # put qubit 0 in superposition
    qc.cx(0, 1)    # entangle: qubit 1 copies qubit 0's *correlation*, not a value
    qc.measure([0, 1], [0, 1])
    return qc


def ghz(n=3):
    """(|00…0> + |11…1>)/√2: all n qubits agree."""
    qc = QuantumCircuit(n, n)
    qc.h(0)
    for i in range(n - 1):
        qc.cx(i, i + 1)
    qc.measure(range(n), range(n))
    return qc


# ---------------------------------------------------------------------------
ORACLES = ("constant_0", "constant_1", "balanced_identity", "balanced_not")


def _deutsch_oracle(kind):
    """U_f |x>|y> = |x>|y XOR f(x)> for the four possible 1-bit functions f."""
    o = QuantumCircuit(2, name=f"Uf[{kind}]")
    if kind == "constant_1":
        o.x(1)
    elif kind == "balanced_identity":      # f(x) = x
        o.cx(0, 1)
    elif kind == "balanced_not":           # f(x) = NOT x
        o.cx(0, 1)
        o.x(1)
    elif kind != "constant_0":
        raise ValueError(f"oracle must be one of {ORACLES}")
    return o


def deutsch(kind):
    """Measures 0 if f is constant and 1 if f is balanced, after ONE call to f.
    A classical computer must call f twice."""
    qc = QuantumCircuit(2, 1)
    qc.x(1)
    qc.h([0, 1])                     # superposition of both inputs, phase-kickback qubit
    qc.compose(_deutsch_oracle(kind), inplace=True)
    qc.h(0)                          # interference turns "global property of f" into one bit
    qc.measure(0, 0)
    return qc


# ---------------------------------------------------------------------------
def grover_2q(marked="11"):
    """Grover search over 4 items (2 qubits). One iteration finds `marked`
    with probability 1. Bit strings are Qiskit order: qubit 1 on the left."""
    if marked not in {"00", "01", "10", "11"}:
        raise ValueError("marked must be a 2-bit string")
    qc = QuantumCircuit(2, 2)
    qc.h([0, 1])
    # Oracle: flip the phase of |marked>. Map marked -> |11>, apply CZ, map back.
    flips = [q for q, bit in enumerate(reversed(marked)) if bit == "0"]
    if flips:
        qc.x(flips)
    qc.cz(0, 1)
    if flips:
        qc.x(flips)
    # Diffuser: reflect about the average amplitude.
    qc.h([0, 1])
    qc.x([0, 1])
    qc.cz(0, 1)
    qc.x([0, 1])
    qc.h([0, 1])
    qc.measure([0, 1], [0, 1])
    return qc


def histogram(counts, width=40):
    """Text histogram, so no plotting library is needed."""
    total = sum(counts.values())
    lines = []
    for outcome in sorted(counts):
        share = counts[outcome] / total
        lines.append(f"  {outcome}  {'#' * round(share * width):<{width}} {share:6.1%} ({counts[outcome]})")
    return "\n".join(lines)


if __name__ == "__main__":
    demos = [("Superposition: H on 1 qubit", superposition(1)),
             ("Superposition: H on 3 qubits (8 equally likely outcomes)", superposition(3)),
             ("Entanglement: Bell state", bell_state()),
             ("Entanglement: GHZ on 3 qubits", ghz(3))]
    for title, qc in demos:
        print(f"\n== {title} ==")
        print(qc.draw(output="text"))
        print(histogram(run(qc, shots=2000, seed=7)))
    print("\n== Deutsch: constant or balanced in one query ==")
    for kind in ORACLES:
        counts = run(deutsch(kind), shots=200, seed=7)
        verdict = "constant" if counts.get("0", 0) == 200 else "balanced" if counts.get("1", 0) == 200 else "?"
        print(f"  {kind:<18} -> measured {counts} -> {verdict}")
    print("\n== Grover: find the marked item among 4 in one iteration ==")
    for m in ("00", "01", "10", "11"):
        print(f"  marked {m}: {run(grover_2q(m), shots=200, seed=7)}")
