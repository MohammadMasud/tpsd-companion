"""
!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
  INTENTIONALLY VULNERABLE CODE - FOR LOCAL LEARNING ONLY - NEVER DEPLOY
  Do not expose this app to a network, do not reuse this code, do not copy
  these patterns into real projects. Run it only on localhost or in tests.
!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!

A tiny Task API (same shape as the capstone, spec 01-product-spec.md) that
contains six classic flaws. Each one is marked with  # VULN-n  and explained in
../README.md. The secure version is ../fixed/app.py; compare them with
    diff -u vulnerable/app.py fixed/app.py
"""
import hashlib
import sqlite3
import traceback

from flask import Flask, g, jsonify, request
from itsdangerous import BadSignature, URLSafeTimedSerializer

# VULN-2: hardcoded secret, committed to source control. Anyone who can read
# the repo can mint a valid token for any user.
SECRET_KEY = "9f2b7c1e4a6d8f0b3c5e7a9d1f3b5c7e"

SCHEMA = """
CREATE TABLE IF NOT EXISTS users (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  username TEXT UNIQUE NOT NULL,
  password_hash TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS tasks (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id INTEGER NOT NULL REFERENCES users(id),
  title TEXT,
  description TEXT,
  status TEXT,
  due_date TEXT
);
"""


def create_app(db_path=":memory:"):
    app = Flask(__name__)
    app.config["DB_PATH"] = db_path
    signer = URLSafeTimedSerializer(SECRET_KEY, salt="auth")

    # One shared connection is fine for a single-threaded teaching app.
    conn = sqlite3.connect(db_path, check_same_thread=False)
    conn.row_factory = sqlite3.Row
    conn.executescript(SCHEMA)
    app.config["CONN"] = conn

    def db():
        return app.config["CONN"]

    def current_user_id():
        header = request.headers.get("Authorization", "")
        if not header.startswith("Bearer "):
            return None
        try:
            return signer.loads(header[7:], max_age=3600)["uid"]
        except BadSignature:
            return None

    @app.before_request
    def load_user():
        g.uid = current_user_id()

    # VULN-6: verbose error leakage. The client receives the exception text,
    # the SQL statement and the full stack trace.
    @app.errorhandler(Exception)
    def on_error(exc):
        return jsonify(error=repr(exc), trace=traceback.format_exc()), 500

    @app.post("/api/auth/register")
    def register():
        body = request.get_json(force=True)
        # VULN-3: unsalted MD5. Identical passwords get identical hashes, and
        # MD5 can be brute-forced at billions of guesses per second.
        pw_hash = hashlib.md5(body["password"].encode()).hexdigest()
        cur = db().execute(
            "INSERT INTO users (username, password_hash) VALUES (?, ?)",
            (body["username"], pw_hash),
        )
        db().commit()
        return jsonify(id=cur.lastrowid, token=signer.dumps({"uid": cur.lastrowid})), 201

    @app.post("/api/auth/login")
    def login():
        body = request.get_json(force=True)
        pw_hash = hashlib.md5(body["password"].encode()).hexdigest()
        row = db().execute(
            "SELECT id FROM users WHERE username = ? AND password_hash = ?",
            (body["username"], pw_hash),
        ).fetchone()
        if row is None:
            return jsonify(error="bad credentials"), 401
        return jsonify(token=signer.dumps({"uid": row["id"]}), tokenType="Bearer")

    @app.get("/api/tasks")
    def list_tasks():
        if g.uid is None:
            return jsonify(error="unauthorized"), 401
        sql = "SELECT id, user_id, title, description, status, due_date FROM tasks WHERE user_id = %d" % g.uid
        status = request.args.get("status")
        if status:
            # VULN-1: SQL injection. User input is concatenated into SQL.
            sql += " AND status = '" + status + "'"
        rows = db().execute(sql).fetchall()
        return jsonify([dict(r) for r in rows])

    @app.post("/api/tasks")
    def create_task():
        if g.uid is None:
            return jsonify(error="unauthorized"), 401
        body = request.get_json(force=True)
        # VULN-5: no input validation. Any title length, any status, any
        # "date" string, even no title at all, is stored as-is.
        cur = db().execute(
            "INSERT INTO tasks (user_id, title, description, status, due_date) VALUES (?, ?, ?, ?, ?)",
            (g.uid, body.get("title"), body.get("description"), body.get("status", "TODO"), body.get("dueDate")),
        )
        db().commit()
        return jsonify(id=cur.lastrowid, title=body.get("title"), status=body.get("status", "TODO")), 201

    @app.get("/api/tasks/<int:task_id>")
    def get_task(task_id):
        if g.uid is None:
            return jsonify(error="unauthorized"), 401
        # VULN-4: IDOR (Insecure Direct Object Reference). The task is looked
        # up by id only, never checked against the logged-in user.
        row = db().execute("SELECT * FROM tasks WHERE id = ?", (task_id,)).fetchone()
        if row is None:
            return jsonify(error="not found"), 404
        return jsonify(dict(row))

    @app.delete("/api/tasks/<int:task_id>")
    def delete_task(task_id):
        if g.uid is None:
            return jsonify(error="unauthorized"), 401
        db().execute("DELETE FROM tasks WHERE id = ?", (task_id,))  # VULN-4 again
        db().commit()
        return "", 204

    return app


if __name__ == "__main__":
    # Bound to localhost on purpose. Never change this to 0.0.0.0.
    create_app("vulnerable.db").run(host="127.0.0.1", port=5001, debug=True)
