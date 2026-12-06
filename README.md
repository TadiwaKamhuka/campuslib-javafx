README.md  
## Release Notes (Post-PR #19)  
- Integrated frontend screens (LoginView, MemberView, SignUpView) with controllers, services, repositories, and DatabaseManager.  
- Enforced deactivated student member login checks and linked-member account selection.  
- Added docs/loan-rules.md alongside core project documentation in /docs. 
  
## Setup and Troubleshooting  
- SeedDataInitializer populates starter records on startup when needed; verify DatabaseManager if startup fails.  
- SessionManager tracks active session state after AuthService sign-in. 
  
## Documentation Index  
- docs/architecture.md: System layers, design patterns, controllers, services, repositories, and database utilities.  
- docs/user-guide.md: User workflows, sign-up, linked members, authentication checks, and daily usage.  
- docs/loan-rules.md: Borrowing limits, loan duration, active-member requirements, and return rules.  
- docs/demo-script.md: Step-by-step walkthrough and verification checklist for presentations.  
- docs/ui-style-guide.md: JavaFX layout, view styling, and screen consistency notes. 
## Live UI Synchronization Flow  
  
## About CampusLib  
CampusLib is a JavaFX library management system built for university/campus operations following an MVC structure with service, repository, and observer components.  
- **What It Does:** Supports user authentication and sign-up (including linked-member selection and blocking login for deactivated student members), member management, book catalog viewing, and book loan/return tracking.  
- **Loan and Account Rules:** Enforces borrowing rules (such as 14-day loan periods, active-member checks, and active loan limits) and initializes starter data when needed. 
