# CampusLib — Architecture & Design Patterns

This document outlines the software architecture and design patterns used in the CampusLib JavaFX application.

---

## 1. Architectural Pattern: MVC (Model-View-Controller)

The application strictly separates concerns into three layers:
* **View (`.fxml` files & UI components):** Handles the user interface layout and presentation.
* **Controller (`controller/` package):** Handles user interactions, button clicks, and UI updates. Controllers do *not* contain database logic or SQL queries.
* **Model (`model/` package):** Contains the JPA entity classes (`User`, `Book`, `Member`, `Loan`) representing the database tables.

---

## 2. Service & Repository Layers

* **Service Layer (`service/`):** Contains the core business rules and logic. Controllers call services to perform actions.
* **Repository Layer (`repository/`):** Handles database access using Hibernate ORM and JPA. Services call repositories to fetch or save data.

---

## 3. Implemented Design Patterns

* **Singleton Pattern:** Used in `DatabaseManager` and `SessionManager` to ensure only one instance exists throughout the application lifecycle.
* **Factory Pattern:** Used in `RepositoryFactory` and `DialogFactory` to manage object creation and standard UI dialogs.
* **Strategy Pattern:** Used for flexible book searching algorithms.
* **Observer Pattern:** Implemented via `DataChangePublisher` and `DataChangeListener` so that tables and dashboard statistics automatically refresh when data changes.  
## Implementation Status  
- **Implemented in develop:** Domain models (Book, Loan, LoanStatus, Member, Role, User), JPA persistence.xml and DatabaseManager, JavaFX views (Login, Main, Dashboard, Book, Loan, Member), CSS theme, and Login/Main controllers.  
- **In Code Review (PR #7 and PR #8):** Database persistence lifecycle validation and Backend Book API (awaiting merge). 
  
## Latest Status Update (PR #10)  
- **In Code Review (PR #10):** Member, Loan, Auth, Session, Observer, Dashboard, and seed data updates (awaiting review/merge into develop). 
  
## Frontend-Backend Wiring and Validation (PR #19)  
- **Controllers Added/Updated:** BookTableController, MemberController, SignUpController, and LoginController wired to LoginView.fxml, MemberView.fxml, and SignUpView.fxml.  
- **Auth and Member Updates:** AuthService blocks logins for deactivated student members and provides getMemberIdsWithAccounts for linked-member selection; MemberService.addMember returns the saved Member.  
- **Data and Checks:** Added DatabaseManager, ExtraChecks, and updated LoanService, BookRepository, UserRepository, and Transactions. 
  
- **Design Patterns and Data Access:** Uses layered MVC with Singleton, Factory, Strategy, and Observer patterns backed by Hibernate 6.6.15.Final over SQLite JDBC 3.49.1.0. 
  
- **Application Entrypoint:** Launched via com.team.campuslib.App using FXML views, CSS stylesheets, and persistence.xml configuration under src/main/resources. 
