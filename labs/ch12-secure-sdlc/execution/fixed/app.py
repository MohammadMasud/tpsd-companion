"""
Fixed version of the teaching Task API. Every  # FIX-n  closes the matching
# VULN-n  in ../vulnerable/app.py.

This is still a teaching app, not a production template. In the real capstone
these controls come from Spring Security, Bean Validation and JPA (see
capstone/specs/01-product-spec.md, NFR-1 and NFR-2).
"""
import json
import logging
import os
import re
import sqlite3
from datetime import date, datetime, timezone

from flask import Flask, g, jsonify, request
from itsdangerous import BadSignature, URLSafeTimedSerializer
from werkzeug.exceptions import HTTPException
from werkzeug.security import check_password_hash, generate_password_hash

VALID_STATUSES = {"TODO", "IN_PROGRESS", "DONE"}
USERNAME_RE = re.compile(r"^[A-Za-z0-9_.-]{3,50}$")

SCHEMA = """
CREATE TABLE IF NOT EXISTS users (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  username TEXT UNIQUE NOT NULL,
  password_hash TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS tasks (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id INTEGER NOT NULL REFERENCES users(id),
  title TEXT NOT NULL CHECK (length(title) BETWEEN 1 AND 120),
  description TEXT CHECK (description IS NULL OR length(description) <= 2000),
  status TEXT NOT NULL DEFAULT 'TODO' CHECK (status IN ('TODO','IN_PROGRESS','DONE')),
  due_date TEXT
);
"""

# Security events go to their own logger as one JSON object per line, so a
# SIEM or log pipeline can parse them (see ../../monitoring/).
security_log = logging.getLogger("security")


def log_event(event, **fields):
    record = {"ts": datetime.now(timezone.utc).isoformat(), "event": event,
              "ip": request.remote_addr, "path": request.path, **fields}
    security_log.warning(json.dumps(record))


def error_body(status, error, message, field_errors=None):
    """One error shape everywhere (spec NFR-2). No stack traces, no SQL."""
    body = {"status": status, "error": error, "message": message,
            "path": request.path, "timestamp": datetime.now(timezone.utc).isoformat()}
    if field_errors:
        body["fieldErrors"] = field_errors
    return jsonify(body), status


def validate_task(body):
    """FIX-5: allow-list validation that mirrors spec FR-3."""
    errors = {}
    title = body.get("title")
    if not isinstance(title, str) or not (1 <= len(title.strip()) <= 120):
        errors["title"] = "required, 1-120 characters"
    desc = body.get("description")
    if desc is not None and (not isinstance(desc, str) or len(desc) > 2000):
        errors["description"] = "at most 2000 characters"
    status = body.get("status", "TODO")
    if status not in VALID_STATUSES:
        errors["status"] = "one of TODO, IN_PROGRESS, DONE"
    due = body.get("dueDate")
    if due is not None:
        try:
            date.fromisoformat(due)
        except (TypeError, ValueError):
            errors["dueDate"] = "ISO date, e.g. 2026-03-01"
    return errors


def create_app(db_path=":memory:", secret_key=None):
    # FIX-2: the secret comes from the environment (or a secret manager) and
    # the app refuses to start without a strong one. Nothing is in Git.
    secret_key = secret_key or os.environ.get("TASK_API_SECRET")
    if not secret_key or len(secret_key) < 32:
        raise RuntimeError("Set TASK_API_SECRET to a random value of 32+ characters "
                           "(e.g. python -c 'import secrets; print(secrets.token_hex(32))')")

    app = Flask(__name__)
    signer = URLSafeTimedSerializer(secret_key, salt="auth")
    conn = sqlite3.connect(db_path, check_same_thread=False)
    conn.row_factory = sqlite3.Row
    conn.executescript(SCHEMA)
    app.config["CONN"] = conn

    def db():
        return app.config["CONN"]

    @app.before_request
    def load_user():
        g.uid = None
        header = request.headers.get("Authorization", "")
        if header.startswith("Bearer "):
            try:
                g.uid = signer.loads(header[7:], max_age=3600)["uid"]
            except BadSignature:
                log_event("auth.invalid_token")

    def require_user():
        if g.uid is None:
            return error_body(401, "Unauthorized", "Authentication required")
        return None

    # FIX-6: generic error responses. Details go to the server log only.
    @app.errorhandler(HTTPException)
    def on_http_error(exc):
        return error_body(exc.code, exc.name, exc.description or exc.name)

    @app.errorhandler(Exception)
    def on_error(exc):
        app.logger.exception("Unhandled error")  # full detail, server side only
        return error_body(500, "Internal Server Error", "Something went wrong")

    @app.post("/api/auth/register")
    def register():
        body = request.get_json(silent=True) or {}
        username, password = body.get("username"), body.get("password")
        errors = {}
        if not isinstance(username, str) or not USERNAME_RE.match(username):
            errors["username"] = "3-50 characters: letters, digits, _ . -"
        if not isinstance(password, str) or not (8 <= len(password) <= 100):
            errors["password"] = "8-100 characters"
        if errors:
            return error_body(400, "Bad Request", "Validation failed", errors)
        # FIX-3: a salted, slow, adaptive hash (scrypt or PBKDF2 via Werkzeug).
        # The capstone uses BCrypt (NFR-1). Never MD5 or SHA-1, never plaintext.
        pw_hash = generate_password_hash(password)
        try:
            cur = db().execute("INSERT INTO users (username, password_hash) VALUES (?, ?)",
                               (username, pw_hash))
        except sqlite3.IntegrityError:
            return error_body(409, "Conflict", "Username already taken")
        db().commit()
        return jsonify(id=cur.lastrowid, token=signer.dumps({"uid": cur.lastrowid})), 201

    @app.post("/api/auth/login")
    def login():
        body = request.get_json(silent=True) or {}
        row = db().execute("SELECT id, password_hash FROM users WHERE username = ?",
                           (body.get("username"),)).fetchone()
        if row is None or not check_password_hash(row["password_hash"], str(body.get("password", ""))):
            log_event("auth.login_failed", username=str(body.get("username"))[:50])
            return error_body(401, "Unauthorized", "Invalid username or password")
        log_event("auth.login_succeeded", user_id=row["id"])
        return jsonify(token=signer.dumps({"uid": row["id"]}), tokenType="Bearer", expiresIn=3600)

    @app.get("/api/tasks")
    def list_tasks():
        if (denied := require_user()):
            return denied
        status = request.args.get("status")
        # FIX-1: allow-list the value AND use a parameterized query.
        if status is not None and status not in VALID_STATUSES:
            log_event("input.rejected", user_id=g.uid, field="status")
            return error_body(400, "Bad Request", "Validation failed",
                              {"status": "one of TODO, IN_PROGRESS, DONE"})
        sql = "SELECT id, title, description, status, due_date FROM tasks WHERE user_id = ?"
        params = [g.uid]
        if status:
            sql += " AND status = ?"
            params.append(status)
        rows = db().execute(sql, params).fetchall()
        return jsonify([dict(r) for r in rows])

    @app.post("/api/tasks")
    def create_task():
        if (denied := require_user()):
            return denied
        body = request.get_json(silent=True)
        if not isinstance(body, dict):
            return error_body(400, "Bad Request", "JSON object expected")
        errors = validate_task(body)
        if errors:
            return error_body(400, "Bad Request", "Validation failed", errors)
        values = (g.uid, body["title"].strip(), body.get("description"),
                  body.get("status", "TODO"), body.get("dueDate"))
        cur = db().execute("INSERT INTO tasks (user_id, title, description, status, due_date) "
                           "VALUES (?, ?, ?, ?, ?)", values)
        db().commit()
        return jsonify(id=cur.lastrowid, title=values[1], status=values[3]), 201

    def owned_task(task_id):
        # FIX-4: every lookup is scoped to the current user. Another user's
        # task is indistinguishable from a missing one (404, spec FR-6).
        row = db().execute("SELECT id, title, description, status, due_date FROM tasks "
                           "WHERE id = ? AND user_id = ?", (task_id, g.uid)).fetchone()
        if row is None:
            log_event("access.denied_or_missing", user_id=g.uid, task_id=task_id)
        return row

    @app.get("/api/tasks/<int:task_id>")
    def get_task(task_id):
        if (denied := require_user()):
            return denied
        row = owned_task(task_id)
        if row is None:
            return error_body(404, "Not Found", "Task not found")
        return jsonify(dict(row))

    @app.delete("/api/tasks/<int:task_id>")
    def delete_task(task_id):
        if (denied := require_user()):
            return denied
        if owned_task(task_id) is None:
            return error_body(404, "Not Found", "Task not found")
        db().execute("DELETE FROM tasks WHERE id = ? AND user_id = ?", (task_id, g.uid))
        db().commit()
        return "", 204

    return app


if __name__ == "__main__":
    logging.basicConfig(level=logging.INFO, format="%(message)s")
    create_app("fixed.db").run(host="127.0.0.1", port=5002, debug=False)
