# QRAttendance — Production Runbook & Cloudflare Tunnel Guide

## 1. Configuration Overrides (Env Vars or JVM Properties)
| Setting | Env Variable | JVM Property (`-D`) | Default |
| :--- | :--- | :--- | :--- |
| SQLite File Path | `ATTENDANCE_DB_PATH` | `attendance.db.path` | `attendance.db` |
| Full JDBC URL | `ATTENDANCE_DB_URL` | `attendance.db.url` | `jdbc:sqlite:attendance.db` |
| HTTP Server Port | `ATTENDANCE_SERVER_PORT` | `attendance.server.port` | `8080` |
| Temp QR Image Path | `ATTENDANCE_QR_FILE` | `attendance.qr.file` | `active_class_qr.png` |

## 2. Build & Automated Verification
```bash
mvn clean test

