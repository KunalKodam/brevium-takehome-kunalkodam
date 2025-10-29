# Brevium Doctor Appointment Scheduler

##  Overview
This project is a small scheduling program built as part of the **Brevium interview exercise**.  
It reads appointment requests from the Brevium API and schedules new appointments according to specific business rules.

---

##  Tech Stack
- **Language:** Java 17  
- **Build Tool:** Maven  
- **HTTP Client:** Java’s built-in `HttpClient`  
- **JSON Parser:** Jackson (`com.fasterxml.jackson.databind.ObjectMapper`)

---

## Scheduling Logic
The scheduler enforces all rules specified in the prompt:

| Constraint | Description |
|-------------|--------------|
| Hours | Appointments can only be scheduled on the hour between **08:00–16:00 UTC** |
| Days | Only weekdays in November–December 2021 |
| Per Doctor | One appointment per doctor per hour |
| Per Patient | Minimum 1 week gap** between a patient’s appointments |
| New Patients | Can only be scheduled at 15:00 or 16:00 UTC |
| Holidays | Appointments **can** be scheduled on holidays |

---

## Project Structure
```
brevium-task/
 ├── App.java          # main entry point (argument parsing + orchestration)
 ├── ApiClient.java    # handles all API communication (GET/POST + token)
 ├── Scheduler.java    # applies scheduling constraints and builds appointments
 ├── pom.xml           # Maven dependencies
 └── README.md         # (this file)
```

---

##  How to Run

### Build the project
```bash
mvn clean package
```

### Arguments List
```bash
--baseUrl https://scheduling.interviews.brevium.com
--token 1336d3ca-c8fb-46bf-b62f-a60b0b3a7833
--dryRun
--tokenQueryName token
--schedulePath /api/Scheduling/Start
--requestsPath /api/Scheduling/AppointmentRequest
--createPath /api/Scheduling/Schedule
--scheduleMethod POST
--requestsMethod GET
--createMethod POST
```

###  Run in **dry-run** mode (no API writes)
```bash
java -jar target/brevium-task-1.0.0.jar   --baseUrl https://scheduling.interviews.brevium.com   --token 1336d3ca-c8fb-46bf-b62f-a60b0b3a7833   --dryRun   --tokenQueryName token
```

### Run for real (POST to the API)
```bash
java -jar target/brevium-task-1.0.0.jar   --baseUrl https://scheduling.interviews.brevium.com   --token 1336d3ca-c8fb-46bf-b62f-a60b0b3a7833   --tokenQueryName token
```

