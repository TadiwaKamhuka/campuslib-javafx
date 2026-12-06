# CampusLib 
  
Desktop library management system built with Java 17 and JavaFX 21.0.2 using a local SQLite database. 
  
## Overview and Objectives  
- **Purpose:** Manage books, members, borrowing, and user roles for a campus library on a single desktop window without a remote database server.  
- **Roles:** Administrator (manage books, members, loans, and approvals) and Student (browse catalog, borrow/view loans, and manage account). 
  
## Features and Screenshots  
- **Features:** Login, self sign-up with linked-member selection, pending/active/inactive status checks, member and book management, loan borrowing/returns, and live UI refresh.  
- **Screenshots:** Place verified screenshots under docs/images/ (login, dashboard, books, members, loans); do not use stock images. 
  
## Technology Stack and Architecture  
- **Stack:** Java 17, Maven 3.9+, JavaFX 21.0.2, Hibernate 6.6.15.Final, SQLite JDBC 3.49.1.0, jBCrypt 0.4, javafx-maven-plugin 0.0.8, main class com.team.campuslib.App.  
- **Architecture:** Layered MVC with controller, service, repository, model, dto, exception, observer, strategy, and util packages. 
  
## Project Structure and Database  
- **Structure:** Source code under src/main/java/com/team/campuslib, FXML/CSS/persistence.xml under src/main/resources, and docs under docs/ (architecture.md, user-guide.md, loan-rules.md, demo-script.md, ui-style-guide.md).  
- **Database:** Local SQLite file (campuslib.db) initialized via Hibernate and DatabaseMigrator; see docs/loan-rules.md for borrowing rules. 
  
## Installation, Running, and Testing  
- **Run:** Clone repository, open in IntelliJ IDEA with JDK 17 or run mvn clean javafx:run.  
- **Testing:** Standalone verification classes exist in src/main/java/com/team/campuslib (such as PersistenceSmokeTest, LoanChecks, ServiceChecks, ExtraChecks, and Pr15AuthChecks); no comprehensive JUnit test suite is claimed. 
  
## Limitations and Documentation Links  
- **Limitations:** User.memberId lacks a database-level uniqueness constraint; verify dashboard stats, overdue behavior, and cross-platform runs before final sign-off.  
- **Docs:** docs/architecture.md, docs/user-guide.md, docs/loan-rules.md, docs/demo-script.md, and docs/ui-style-guide.md. 
