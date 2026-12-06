# Dormitory Management System

A JavaFX desktop application for managing dorm rooms, residents, contracts, invoices and service requests. Administrators assign beds and confirm payments, students view their room and submit requests, and maintenance staff handle repairs.

For screen-by-screen instructions, see the [User Guide](USER_GUIDE.md). For an explanation of the implementation and its OOP principles, open the [Oral Defense Guide](PROJECT_DEFENSE_GUIDE.html) in a browser.

## Run locally

Use a JDK with Java 11 or later, Apache Maven and a running PostgreSQL server. The Maven build targets Java 11 and supplies JavaFX 17.0.13 and the PostgreSQL JDBC driver 42.7.4. Check which JDK Maven is using with `mvn -version`.

1. Connect to PostgreSQL using pgAdmin or `psql`. While connected to an existing database such as `postgres`, create the application database once.

   ```sql
   CREATE DATABASE dorm_management;
   ```

2. Check the connection settings in [DatabaseConnection.java](src/main/java/com/dorm/db/DatabaseConnection.java). The defaults are `jdbc:postgresql://localhost:5432/dorm_management`, user `postgres` and password `postgres`. Set `URL`, `USER` and `PASS` to match your local installation. The database user needs permission to create tables in the target schema and read and write their data.

3. Open a terminal in `Dorm_Management`, the directory containing [pom.xml](pom.xml), and start the application. From an IDE, open this same directory as a Maven project and run the `javafx:run` goal.

   ```sh
   mvn clean javafx:run
   ```

4. When the **Login** window appears, sign in with a dorm account from the table below. On a fresh database, the admin dashboard opens with no physical rooms yet. Choose **Rooms & Residents** to add the first one.

### First-run accounts and data

| Role | Username | Password on a fresh database | First screen |
| --- | --- | --- | --- |
| Administrator | `admin` | `admin123` | Dashboard |
| Maintenance staff | `staff` | `staff123` | Repair Requests |
| Student | Student ID, e.g. `10422001` | Set by an admin when issuing the dorm account | My Room & Profile |

At startup the app runs [schema.sql](src/main/resources/schema.sql). It seeds each of three tables if that table is empty. The defaults are two login accounts, three room types (2, 4 and 6 beds), and four student profiles (`10422001` through `10422004`). An admin creates the actual rooms and issues student logins. Later launches reuse the records in PostgreSQL. See [DatabaseSetup.java](src/main/java/com/dorm/db/DatabaseSetup.java).

## Project layout

| Location | Responsibility |
| --- | --- |
| [App.java](src/main/java/com/dorm/App.java) | Starts JavaFX, initializes the database and loads the login screen. |
| [FXML views and CSS](src/main/resources/com/dorm/) and [UI controllers](src/main/java/com/dorm/ui/controller/) | Define screens, handle user input and call services. |
| [Services](src/main/java/com/dorm/service/) and [utilities](src/main/java/com/dorm/util/) | Enforce permissions and business rules, validate input and coordinate workflows. |
| [Domain models](src/main/java/com/dorm/model/) | Represent accounts, students, room types, rooms, contracts, invoices and requests. |
| [DAOs](src/main/java/com/dorm/dao/) and [database utilities](src/main/java/com/dorm/db/) | Map objects to SQL rows, manage the JDBC connection and commit or roll back transactions. |

For example, selecting **Assign** calls the contract service. It checks the student and room, then saves the contract and updates room occupancy in one transaction. An invoice belongs to a contract, which identifies the student and room for that charge.

## Startup troubleshooting

| Symptom | What to check |
| --- | --- |
| Maven cannot find a project | Run the command from the directory containing `pom.xml`. |
| Maven cannot compile for release 11 | Run `mvn -version` and check that it points to a JDK supporting release 11. |
| The app reports a database connection error before Login | Check that PostgreSQL is running, the database exists, and the host, port, user and password match the connection settings above. |
| Login opens but the example credentials fail | Use the **application** account for this database. Setup seeds the admin and staff accounts only when the account table is empty. A student needs an admin-issued login. |
