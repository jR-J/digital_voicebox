import sqlite3
from contextlib import contextmanager
from pathlib import Path
from typing import Iterator

from .config import settings


def _connect() -> sqlite3.Connection:
    conn = sqlite3.connect(settings.db_path, check_same_thread=False)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON")
    return conn


@contextmanager
def get_connection() -> Iterator[sqlite3.Connection]:
    conn = _connect()
    try:
        yield conn
        conn.commit()
    except Exception:
        conn.rollback()
        raise
    finally:
        conn.close()


def init_db() -> None:
    Path(settings.db_path).parent.mkdir(parents=True, exist_ok=True)
    with get_connection() as conn:
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS complaints (
                tracking_code TEXT PRIMARY KEY,
                school TEXT NOT NULL,
                category TEXT NOT NULL,
                description TEXT NOT NULL,
                status TEXT NOT NULL,
                timestamp INTEGER NOT NULL,
                resolved_timestamp INTEGER
            )
            """
        )

        # Migration for existing DBs missing resolved_timestamp
        columns = {
            row["name"]
            for row in conn.execute("PRAGMA table_info(complaints)").fetchall()
        }
        if "resolved_timestamp" not in columns:
            conn.execute("ALTER TABLE complaints ADD COLUMN resolved_timestamp INTEGER")

        # Backfill missing resolved timestamps for already-resolved rows
        conn.execute(
            """
            UPDATE complaints
            SET resolved_timestamp = ?
            WHERE status = 'RESOLVED' AND resolved_timestamp IS NULL
            """,
            (int(__import__("time").time() * 1000),),
        )

        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS audit_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                event_type TEXT NOT NULL,
                details TEXT NOT NULL,
                timestamp INTEGER NOT NULL
            )
            """
        )
