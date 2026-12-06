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
  
## Implemented Feature Highlights  
- **Members and Accounts:** One-step member registration with login creation; unique emails and usernames; view, search, add, and edit members; toggle active status (blocks deactivation if books are currently on loan).  
- **Member Deletion and Anonymisation:** Blocks deletion if books are currently on loan; permanently deletes members with no loan history; anonymises and marks as deleted members with loan history while keeping loan records, removing login access, and allowing email/username reuse.  
- **Roles, Loans, and Audit Log:** Admin vs. student role separation (admin-only member management); borrowing/returning updates available copies, tracks member loan history, and marks overdue loans automatically; member registration, activation, deactivation, and deletion are logged in an audit log.  
- **UI, Persistence, and Security:** JavaFX with observer-based data refresh, embedded SQLite via Hibernate/JPA with first-run sample data, and BCrypt password hashing. 
  
## Verified Service and Policy Details  
- **Registration and Security:** MemberRegistrationService.signUp creates pending STUDENT member and login records in one transaction (refused when already logged in); admin registerMember creates active accounts; enforces 3-char minimum username, 8-char minimum password, unique email/username, trimmed/lowercased fields, BCrypt password hashing only, and up to 8 retries on SQLite busy/locked errors.  
- **Member Lifecycle and Status:** Admin-only MemberService supports list, search, view, add, edit, activate (clearDeactivated), deactivate (markDeactivated), and delete; blocks deletion with open loans; anonymizes and marks deleted members with loan history (removing login, preserving loan records); inactive without deactivated_at means pending approval (legacy deactivations stamped in Migration 3).  
- **Audit Log and Borrowing Rules:** AuditLog.record tracks sign-up, admin registration, activation, deactivation, and deletion; LoanService restricts student borrowing to self and admin borrowing to active members, enforces available copies, no duplicate open loan per book, 5 open-loan limit, 14-day due date, atomic copy decrements, admin-only returns, no duplicate returns, and automatic overdue marking before displaying loan lists. 
