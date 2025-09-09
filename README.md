# Experience Ranking Algorithm Setup with Spring Boot and Maven
This project implements a robust experience ranking algorithm using Spring Boot. It enables scheduling based on ranked preferences by users, ensuring optimal learner satisfaction and adherence to administrative constraints.
# Prerequisites
To successfully set up the Ranking Algorithm with Spring Boot, ensure the following tools and environments are installed and configured:

* IntelliJ IDEA – The IDE for development.
* Postman – To test the API endpoints.
* JDK 17.0 – Ensure Java 17 is installed to match the application’s requirements.
* Maven – For dependency management and building the application.
* Git – To clone the project repository.

# Step-by-Step Guide
* Clone the GitHub Repository
  Open a terminal in your desired workspace directory and run the following command to clone the repository:
  [git clone] (https://github.com/InvoZone/fenix-alma-ranking.git)<br>
  After cloning the repository, navigate to the repository folder and check out the specific branch for the scheduler functionality:<br>
  [cd fenix-alma-ranking] [git checkout main]
# Open the Project in IntelliJ IDEA
*  Open IntelliJ IDEA:<br>
   Click on File > Open and navigate to the cloned project folder (fenix-alma-ranking).<br>
   Wait for the project to load and for IntelliJ to resolve all Maven dependencies.<br>
   Build and Run the Application<br>
   In IntelliJ IDEA, navigate to the Run menu and click Run.... Select the application class (typically named Application or SchedulerApplication) to start the application.
   Alternatively, you can use Maven to build and run the application from the terminal:<br>
- mvn spring-boot:run

# Testing the Scheduler with Postman
Once the application is running, you can test the Scheduler endpoint using Postman.<br>
* Open Postman
* Create a new POST request and set the URL to: http://localhost:8080/api/v1/rankingAlgorithm
* In the body, provide the appropriate payload (e.g., learner preferences and constraints).

* Send the request to verify the response.