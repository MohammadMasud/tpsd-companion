import importlib.util
import os
import secrets
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent.parent


def load(variant):
    """Import vulnerable/app.py or fixed/app.py under a unique module name."""
    spec = importlib.util.spec_from_file_location(f"{variant}_app", HERE / variant / "app.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


@pytest.fixture
def vuln_module():
    return load("vulnerable")


@pytest.fixture
def fixed_module():
    # Exercise 3: TPSD_FIXED_VARIANT=mine pytest  -> tests your own fix in mine/app.py
    return load(os.environ.get("TPSD_FIXED_VARIANT", "fixed"))


class Api:
    """Small helper so tests read like an attacker's script."""

    def __init__(self, app):
        self.app = app
        self.client = app.test_client()

    def register(self, username, password="correct-horse-1"):
        r = self.client.post("/api/auth/register", json={"username": username, "password": password})
        assert r.status_code == 201, r.get_data(as_text=True)
        return r.get_json()["token"]

    def headers(self, token):
        return {"Authorization": f"Bearer {token}"}

    def create_task(self, token, **body):
        body.setdefault("title", "A task")
        return self.client.post("/api/tasks", json=body, headers=self.headers(token))

    def get(self, path, token=None):
        return self.client.get(path, headers=self.headers(token) if token else {})


def seeded(app):
    """Alice and Bob, each with one task. Returns (api, alice_token, bob_token, alice_task_id)."""
    api = Api(app)
    alice = api.register("alice")
    bob = api.register("bob")
    r = api.create_task(alice, title="Alice: renew passport", description="private", status="TODO")
    alice_task = r.get_json()["id"]
    api.create_task(bob, title="Bob: buy milk", status="TODO")
    return api, alice, bob, alice_task


@pytest.fixture
def vuln(vuln_module):
    return seeded(vuln_module.create_app())


@pytest.fixture
def fixed(fixed_module):
    return seeded(fixed_module.create_app(secret_key=secrets.token_hex(32)))
