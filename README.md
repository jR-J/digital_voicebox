# Nkumba Digital VoiceBox

The Digital VoiceBox is a desktop application for collecting student feedback and managing grievances. It is built with Java Swing and stores complaints and audit events in a local SQLite database.

## Features

- Student portal for submitting feedback by school and category. A tracking code is generated for each submission.
- Admin portal with an all-schools view or a school-specific view.
- Complaint status management: pending, under review, and resolved.
- Persistent complaint and audit-log storage in SQLite.
- Debouncing of rapid submit clicks and a limit of three submissions per 30-second window.
- Scheduled reminders for pending complaints and optional desktop tray notifications.
- Automatic deletion of resolved complaints after the configured retention period.

## Requirements

- JDK 25. The Maven compiler configuration targets Java 25.
- Apache Maven.

The SQLite JDBC driver is declared in `pom.xml` and will be resolved by Maven.

## Build and run

Run these commands from the project root:

```shell
mvn clean compile
mvn exec:java
```

The Maven Exec plugin is configured to launch `com.nkumba.voicebox.Main`; there is no need to specify the main class on the command line.

To run from an IDE, import the project as a Maven project and run `com.nkumba.voicebox.Main`.

## Using the application

The launcher offers three options:

1. **Student Anonymous Portal** — choose a school and feedback category, enter details, and submit. The app displays a tracking code after submission.
2. **Admin / Dean Login Portal** — choose a school or the all-schools role, then sign in to review and update feedback.
3. **Combined Student/Admin View** — opens one window with the student submission form and admin dashboard side by side, with the audit log below. This view does not show the separate admin login dialog.

The admin portal includes a feedback dashboard and an audit-log view. Admins can inspect submissions and mark them under review or resolved. Desktop tray notifications can be enabled or disabled from **Settings**; the preference is saved between runs. Tray notifications also depend on operating-system support.

## Data, privacy, and demo limitations

- SQLite data is stored in `voicebox.db` in the application's **current working directory**. Run Maven from the project root to use the database file there. The admin dashboard initializes the database schema; on a fresh install, open the admin dashboard once before submitting from the student-only portal.
- The root `.gitignore` excludes `target/` build output and `voicebox.db` local data. Do not commit the database because it may contain complaint or audit information.
- The database is local to the machine and is not encrypted by the application. Protect the file and back it up if its contents need to be retained.
- The student form does not request a name or account, but free-text feedback may identify its author. Avoid describing submissions as guaranteed anonymous.
- Admin authentication currently uses hard-coded demo passwords. This is a demonstration implementation, not production authentication; do not deploy it with real student data without replacing the login and adding appropriate security controls.
- Pending-complaint reminders use a 30-second escalation timer. The admin dashboard schedules reminders for pending feedback and restores timers when it opens; these are in-app timers, not a durable external notification service.

## Resolved-feedback retention

Resolved complaints are currently configured to be deleted **10 seconds** after they are marked resolved. The admin dashboard checks for expired entries every second while it is active and also performs a check when it opens. This short interval is suitable only for demonstration.

To change the retention period, edit `RESOLVED_RETENTION_MILLIS` in `src/main/java/com/nkumba/voicebox/ui/AdminDashboardPanel.java`. For example, 30 days can be expressed as:

```java
private static final long RESOLVED_RETENTION_MILLIS =
        30L * 24L * 60L * 60L * 1000L;
```

Changing the value affects the application’s cleanup behavior; it does not restore complaints that have already been deleted.

## Project layout

```text
src/main/java/com/nkumba/voicebox/
├── Main.java                 # Application launcher
├── bus/                      # Event bus
├── database/                 # SQLite persistence
├── event/                    # Complaint, status, and escalation events
├── model/                    # Complaint and school models
├── technique/                # Debouncing, throttling, scheduling, and workers
└── ui/                       # Student and admin Swing interfaces
```
