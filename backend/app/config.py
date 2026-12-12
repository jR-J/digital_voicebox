import os
from dataclasses import dataclass, field


def _split_csv(value: str) -> list[str]:
    return [item.strip() for item in value.split(",") if item.strip()]


@dataclass
class Settings:
    app_name: str = "VoiceBox API"
    db_path: str = os.getenv("VOICEBOX_DB_PATH", "voicebox.db")
    cors_origins: list[str] = field(
        default_factory=lambda: _split_csv(
            os.getenv(
                "VOICEBOX_CORS_ORIGINS",
                "http://localhost:5500,http://127.0.0.1:5500,http://localhost:3000,http://127.0.0.1:3000,http://localhost:8080,http://127.0.0.1:8080",
            )
        )
    )
    super_admin_password: str = os.getenv("VOICEBOX_SUPER_ADMIN_PASSWORD", "admin123")
    dean_password: str = os.getenv("VOICEBOX_DEAN_PASSWORD", "dean123")
    resolved_retention_ms: int = int(os.getenv("VOICEBOX_RESOLVED_RETENTION_MS", str(10 * 1000)))


settings = Settings()
