# Lab 16: Quantum computing, hands on (superposition, entanglement, Deutsch, Grover)

## Book chapter and sections
**Chapter 16: Get ready for Quantum Computing** (pp. 212–216): *Superpositions*, *Entanglement* (and interference), *Qubit*, *IBM Q* and *AWS Braket*.

The book's position is honest. Quantum computers don't yet solve everyday business problems, but they may become "the mother of all disruptions", they are a "cloud first" technology you can already touch through IBM and AWS, and learning them is a worthwhile intellectual exercise that runs counter to classical intuition. This lab lets you touch them for free, on a local simulator, and shows the code you would use on real hardware.

## Learning goals
- Build and measure a **superposition** (Hadamard gate), and explain why the result is a probability distribution, not a value
- Build a **Bell state**, and show that entangled measurements are perfectly correlated while each one alone is random
- See **interference** do useful work in **Deutsch's algorithm** (one query instead of two) and a 2-qubit **Grover search** (one step instead of up to three guesses)
- **Test probabilistic programs** statistically (chi-square), a skill that transfers to any randomized code
- Know how to submit the same circuits to **IBM Quantum** and **Amazon Braket**, and what that costs

## Prerequisites
- Python 3.10 or later, **or** Docker
- `pip install -r requirements.txt` (Qiskit 1.x/2.x and Qiskit Aer, about 150 MB)
- No account is needed for this lab. IBM Quantum and AWS accounts are needed only for the optional cloud section

## How to run
```bash
cd labs/ch16-quantum
python -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
python src/circuits.py        # draws each circuit and prints text histograms
pytest -q                     # statistical tests on measurement distributions

# Docker only
docker run --rm -v "$PWD":/lab -w /lab python:3.11-slim sh -c \
  "pip install -q -r requirements.txt && pytest -q && python src/circuits.py"

# Notebook (optional; adds matplotlib histograms)
pip install jupyterlab matplotlib pylatexenc && jupyter lab notebooks/ch16-quantum.ipynb
```

### What each circuit shows
| Circuit | Book concept | Expected result | How the test checks it |
|---|---|---|---|
| `superposition(1)` | Superposition: "both 0 and 1 at the same time" | about 50% `0`, 50% `1` | chi-square vs 50/50 at p = 0.001 |
| `superposition(3)` | n qubits hold 2ⁿ amplitudes ("the power of exponent") | 8 outcomes, about 12.5% each | chi-square, df = 7 |
| `bell_state()` | Entanglement: "the state of one particle is synchronized with the other" | only `00` and `11`, never `01` or `10` | no disagreements, plus chi-square |
| `ghz(3)` | entanglement across 3 qubits | only `000` and `111` | chi-square |
| `deutsch(oracle)` | Interference used to compute | `0` means constant, `1` means balanced, every shot | exact |
| `grover_2q(marked)` | quantum search | the marked item with probability 1 | exact (state vector and shots) |

> **A precise note on entanglement.** The book describes entanglement as letting you "peek into the state through one particle without affecting the other". In today's physics, measuring one qubit of a Bell pair *does* collapse the joint state: you learn the other's outcome, but no information travels and you can't control the result. The Bell-state test shows exactly this: each qubit alone is a fair coin, and the pair always agrees.

## Testing probabilistic code
You can't `assert counts == {"0": 1000, "1": 1000}`. `tests/test_circuits.py` uses a **chi-square goodness-of-fit** test with a fixed critical value (p = 0.001), fixed simulator seeds for repeatability, and **exact** checks wherever the theory says the outcome is certain (Deutsch, Grover, and "Bell never disagrees"). The same technique works for testing load balancers, A/B bucketing and random sampling in ordinary software.

## Running on real hardware (optional; needs an account)

### IBM Quantum (Qiskit Runtime)
1. Create an account at <https://quantum.cloud.ibm.com/> and copy your API key. Free plans include limited monthly QPU time. Check the current plan terms.
2. `pip install qiskit-ibm-runtime`
3. Save your credentials **once**, outside the repo. Never commit the token:
```python
from qiskit_ibm_runtime import QiskitRuntimeService
QiskitRuntimeService.save_account(channel="ibm_quantum_platform", token="<YOUR_API_KEY>", overwrite=True)
```
4. Run the Bell state:
```python
from qiskit.transpiler.preset_passmanagers import generate_preset_pass_manager
from qiskit_ibm_runtime import QiskitRuntimeService, SamplerV2 as Sampler
from circuits import bell_state

service = QiskitRuntimeService()
backend = service.least_busy(operational=True, simulator=False)
isa = generate_preset_pass_manager(backend=backend, optimization_level=1).run(bell_state())
job = Sampler(mode=backend).run([isa], shots=1000)
print(backend.name, job.job_id())
counts = job.result()[0].data.c.get_counts()   # 'c' is the classical register name
print(counts)    # expect mostly 00 and 11, plus a few 01/10 from hardware noise
```
Jobs wait in a queue, sometimes for minutes or hours. Real devices are **noisy**, so the "never disagree" test would fail on hardware. That is a great discussion point (Exercise 4). Channel names and plans change, so check the current Qiskit Runtime docs.

### Amazon Braket
1. Run locally for free first: `pip install amazon-braket-sdk && python src/braket_bell.py` uses Braket's `LocalSimulator`.
2. For managed simulators or QPUs: enable Braket in the AWS console, run `aws configure`, then use an S3 bucket for results.
```python
from braket.aws import AwsDevice
from braket.circuits import Circuit

device = AwsDevice("arn:aws:braket:::device/quantum-simulator/amazon/sv1")  # managed simulator
task = device.run(Circuit().h(0).cnot(0, 1), shots=1000)
print(task.result().measurement_counts)
```
QPU device ARNs (IonQ, Rigetti, IQM and others; the book mentions AWS's 2019 partners Rigetti, IonQ and D-Wave) change over time. List them with `aws braket search-devices`. **QPU tasks are billed per task and per shot.** Check pricing, set an AWS budget alert, and start with the simulators.

## Exercises

### 1. Coins and correlations
Run `python src/circuits.py`. Change the Bell circuit to add `qc.x(1)` after the `cx`.
**Acceptance criteria:** predict the new histogram **before** running it, then confirm. Write a test for this "anti-correlated" Bell state in `tests/test_circuits.py`, with exact checks where possible and chi-square elsewhere.

### 2. How many shots?
With `superposition(1)`, run 10, 100, 1,000 and 10,000 shots, five seeds each, and record the share of `0`.
**Acceptance criteria:** a table, and one sentence relating the spread to `1/sqrt(shots)`. Explain why the test suite uses 4,000 shots and p = 0.001, and what would happen with p = 0.05 across 20 tests.

### 3. Deutsch, explained
For each of the four oracles, trace the state after every gate (use `probabilities()`, or `Statevector` step by step).
**Acceptance criteria:** you can explain in plain words why one query is enough, and why this "speed-up" doesn't make Deutsch useful in practice (it is a toy that demonstrates interference).

### 4. Noise (simulated hardware)
Use `qiskit_aer.noise` to add a 2% depolarizing error to `cx` gates, and run the Bell state again.
**Acceptance criteria:** the histogram now contains some `01`/`10`. Change the Bell test so it would pass on noisy hardware (for example, disagreement under 5%), and explain why tests for real QPUs need tolerances.

### 5. Grover on 3 qubits
Extend Grover to 3 qubits (8 items).
**Acceptance criteria:** with the optimal number of iterations (2), the marked item has probability of about 94.5%, verified by a test using `probabilities()`. Explain what happens with 3 iterations ("overcooking").

### 6. Cloud run (optional)
Run the Bell state on an IBM Quantum device or with Braket's SV1 simulator.
**Acceptance criteria:** the job id, the backend name, the counts, and a short note on queue time, noise and cost. **No tokens or keys appear in your code or commits.**

## Use your agent
1. *"Explain each gate in this circuit and the state vector after each step, for someone who knows linear algebra but no quantum physics: (paste `qc.draw()`)."*
2. *"Write a pytest test for a quantum circuit whose output is probabilistic. Use a chi-square goodness-of-fit test with a fixed critical value and no SciPy, plus exact checks for outcomes that should be impossible."*
3. *"Add a depolarizing noise model to `run()` behind an optional parameter, without changing the existing behavior or tests."*
4. *"Port `bell_state()` and `grover_2q()` to the Amazon Braket SDK and run them on LocalSimulator. Show that the results match Qiskit's."*

## Review the agent's output
- [ ] Qiskit's API changed a lot between 0.x, 1.x and 2.x (`execute()`, `Aer` from `qiskit`, and `backend.run` on IBM hardware are gone). Does its code run with the versions in `requirements.txt`?
- [ ] Bit order: Qiskit prints qubit 0 on the **right**. Did it get bitstrings backwards?
- [ ] Are the statistical tests sound (a fixed threshold, enough shots, seeds), or will they be flaky? Did it "fix" a flaky test by loosening it until it can't fail?
- [ ] Did it put an IBM token or AWS keys in code, a notebook output, or a committed file?
- [ ] Did it submit jobs to **paid** hardware without asking? Agents should never spend money on your behalf without explicit approval.
- [ ] Does its explanation overclaim, for example "quantum computers try all answers in parallel and pick the right one"? The useful speed-ups come from interference, not from simply "trying everything".

## Reflection questions
1. The book suggests that with quantum hardware "we may not mind much if our algorithm's cost is O(n) instead of O(log n)". Having seen Grover, which problems do you expect to benefit, and which won't?
2. Why might quantum computing be a "cloud first" technology rather than something on your laptop?
3. What is the threat to today's encryption (the book: "a threat to the classical computation"), and what is post-quantum cryptography? How does this connect to Chapter 12's monitoring example about AES?
4. How did testing probabilistic code here change how you think about testing randomized classical code?
5. The book admits quantum computers have no practical business use "at this very moment". How do you decide how much time to invest in an emerging technology?
