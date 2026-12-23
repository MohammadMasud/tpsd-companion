"""
The Bell state with the Amazon Braket SDK.

Runs on Braket's LocalSimulator by default (no AWS account, no cost):
    pip install amazon-braket-sdk
    python src/braket_bell.py

To run on a managed simulator or real hardware, you need an AWS account,
Braket enabled in a supported region, credentials (aws configure), and an S3
bucket for results. Hardware tasks cost money per task and per shot. Check
current pricing first.
    python src/braket_bell.py --device arn:aws:braket:::device/quantum-simulator/amazon/sv1
"""
import argparse

from braket.circuits import Circuit


def bell():
    return Circuit().h(0).cnot(0, 1)   # Braket measures all qubits at the end by default


def main(argv=None):
    p = argparse.ArgumentParser()
    p.add_argument("--device", default="local", help="'local' or a Braket device ARN")
    p.add_argument("--shots", type=int, default=1000)
    args = p.parse_args(argv)

    circuit = bell()
    print(circuit)
    if args.device == "local":
        from braket.devices import LocalSimulator
        device = LocalSimulator()
    else:
        from braket.aws import AwsDevice
        device = AwsDevice(args.device)
        print("Device status:", device.status)
    task = device.run(circuit, shots=args.shots)
    print("counts:", dict(task.result().measurement_counts))


if __name__ == "__main__":
    main()
