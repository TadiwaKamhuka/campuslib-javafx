# CampusLib 
  
Desktop library management system built with Java 17 and JavaFX 21.0.2 using a local SQLite database. 
  
## Overview, Scope, and Objectives  
- **Purpose:** Digitizes book, member, borrowing/return, and user-account management for a campus library in a single desktop window without a remote database server, REST API, or cloud database.  
- **Roles:** Administrator (manages books, members, loans, approvals, and returns) and Student (browses catalog, borrows/views loans, and manages account). 
  
## Registration, Approval, and Security  
- **Public Sign-Up:** MemberRegistrationService.signUp creates a member and STUDENT login in one transaction starting inactive (pending admin approval), and refuses sign-up if someone is already logged in.  
- **Admin Registration and Validation:** registerMember is admin-only and creates an active member and login; validates member fields, username (minimum 3 characters), password (minimum 8 characters), and unique email/username, trimming and lowercasing fields where relevant.  
- **Password Hashing and Lock Retries:** Hashes passwords with BCrypt (jBCrypt 0.4) before saving (storing only the hash) and retries SQLite busy/locked errors up to 8 times before returning a system-is-busy error. 
  
## Member Lifecycle, Status Policy, and Audit Log  
- **Admin Member Management:** Admin-only MemberService supports listing, searching, viewing, adding, editing, activating (approving pending sign-ups via clearDeactivated), deactivating (via markDeactivated), and deleting members, toggling linked login state accordingly.  
- **Deletion and Anonymization:** Blocks deactivation or deletion when open loans exist; permanently removes members with no loan history; anonymizes and marks as deleted members with loan history while keeping loan records, deleting the login, and allowing email/username reuse.  
- **Pending vs. Deactivated and Audit Log:** Inactive status with no deactivated_at timestamp indicates pending approval (awaiting approval), whereas previously deactivated members keep the deactivated message (legacy deactivations stamped in Migration 3); AuditLog.record logs sign-up, admin registration, activation, deactivation, and deletion. 
  
## Loans, UI, and Screenshots  
- **Loan Rules:** LoanService allows students to borrow only for themselves and admins to borrow for active members, requires an available copy and no existing open loan for that book, enforces a 5-loan limit and 14-day due date, decrements copy counts atomically, restricts returns to admins, prevents double returns, and marks overdue loans automatically before loan lists are shown.  
- **UI and Screenshots:** JavaFX FXML/CSS interface (no dark mode, gradients, unnecessary shadows, custom fonts, extra icon libraries, or extra UI frameworks) with observer-based refresh; place genuine screenshots under docs/images/ (login, dashboard, books, members, loans) rather than stock images. 
  
## Technology Stack, Architecture, and Project Structure  
- **Stack:** Java 17, Maven 3.9+, JavaFX 21.0.2, Hibernate 6.6.15.Final, SQLite JDBC 3.49.1.0, jBCrypt 0.4, javafx-maven-plugin 0.0.8, main class com.team.campuslib.App.  
- **Architecture and Structure:** Layered MVC with controller, service, repository, model, dto, exception, observer, strategy, and util packages under src/main/java/com/team/campuslib, FXML/CSS/persistence.xml under src/main/resources, and docs under docs/ (architecture.md, user-guide.md, loan-rules.md, demo-script.md, ui-style-guide.md). 
  
## Database, Running, Testing, and Limitations  
- **Database and Running:** Local SQLite database (campuslib.db) initialized via Hibernate and DatabaseMigrator with first-run seed data; run via IntelliJ IDEA (JDK 17) or mvn clean javafx:run.  
- **Testing and Limitations:** Standalone verification classes exist in src/main/java/com/team/campuslib (such as PersistenceSmokeTest, LoanChecks, ServiceChecks, ExtraChecks, and Pr15AuthChecks) rather than a verified JUnit test suite; User.memberId lacks a database-level uniqueness constraint, and dashboard statistics, overdue edge cases, loan history exposure, and cross-platform runs should be confirmed against the final build. 
