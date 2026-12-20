# A2_ASE_Project
# LHM - Manage Treatment Course

## Project Description
This project is a Java-based treatment course management system for LH Medical Company (LHM). It supports the management of treatment courses, from initial creation and service selection through to cancellation, restarting and completion.

## Technologies Used
- Java
- NetBeans IDE
- JUnit 4
- Object Constraint Language (OCL) implemented through Java validation methods

## Main Features
- Client and practitioner management
- Treatment course management
- Medical service selection
- Treatment cost and insurance calculations
- Specialist referrals
- Notifications
- Business rule validation
- Unit and integration testing

## Design
The project uses object-oriented programming principles and the Bridge design pattern to separate treatment course types from medical service types.

## Project Structure
- `lhm.model` – Domain classes, treatment courses and medical services.
- `lhm.system` – Main system operations.
- `lhm.ocl` – Business rule validation.
- `lhm.app` – Main class and predefined demonstration data.
- Test packages – JUnit 4 test classes.

## Running the Project
1. Open the project in NetBeans.
2. Navigate to `Source Packages → lhm.app → Main.java`.
3. Right-click `Main.java` and select **Run File** to start the console demonstration.

## Running Tests
1. Open the project in NetBeans.
2. Right-click the project.
3. Select **Test** to run the JUnit 4 test suite.

The final test run completed with 107 tests passed and 0 failed.
