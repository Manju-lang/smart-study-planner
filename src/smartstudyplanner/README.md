# Smart Study Planner

The project keeps its Java 17 desktop application and adds a browser-based dashboard. The web application uses the existing models, services, scheduling and progress calculations, and CSV persistence; it does not require Spring Boot or an external database.

## Run the web application on Windows

1. Install a JDK 17 or newer and make sure `java` and `javac` are available on `PATH`.
2. Double-click `run.bat`, or run it from Command Prompt.
3. The script compiles the Java sources into `out`, starts the built-in HTTP server on `127.0.0.1:8080`, and opens one Google Chrome tab at the local dashboard.

`build.bat` compiles the project without starting the server. Existing source and data files are not removed during build or launch. On a fresh install, the existing planner initialization logic creates its starter dataset; when any planner CSV already exists, that data is loaded instead.

The default data folder is `data` next to the scripts. Set `SMARTSTUDYPLANNER_DATA_DIR` before running `run.bat` to use an existing data folder elsewhere. The same location can be selected with the Java property `-Dsmartstudyplanner.dataDir=<path>`.

The server is bound to the local machine only. Its static frontend is in `web/`; browser navigation is handled in the same tab.

## Web API

- `GET /api/state` — profile, subjects, tasks, sessions, and current progress statistics
- `GET /api/schedule` — scheduler-generated study blocks and ranked recommendations
- `GET|POST /api/subjects`, `PUT|DELETE /api/subjects/{id}` — subject management
- `GET|POST /api/tasks`, `PUT|DELETE /api/tasks/{id}`, `PATCH /api/tasks/{id}/status` — task management
- `POST /api/sessions` — persist a finished focus session
- `PUT /api/profile`, `PATCH /api/profile/theme` — profile and theme preferences

Validation and persistence are handled by the existing Java domain models and services. The existing CSV files remain the durable data store.
