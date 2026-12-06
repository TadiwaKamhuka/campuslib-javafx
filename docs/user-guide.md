# CampusLib — User Guide

This guide explains how to use the CampusLib application as both an Administrator and a Student.

---

## 1. Administrator Guide

Administrators have full control over books, members, and library loans.

* **Logging In:** Enter your admin credentials on the login screen.
* **Managing Books:** 
  * Navigate to the **Books** screen from the sidebar.
  * Click **"+ Add Book"** to register a new book into the system.
  * Use the **Edit** or **Delete** buttons on any book row to modify or remove book records.
* **Managing Members:**
  * Navigate to the **Members** screen.
  * Click **"+ Add Member"** to register a new student account.
* **Processing Returns:**
  * Navigate to the **Loans** screen.
  * Click **"Process Return"** to record when a student brings back a borrowed book, updating the available copies automatically.

---

## 2. Student Guide

Students can browse the catalog and borrow available books.

* **Logging In:** Enter your student credentials on the login screen.
* **Browsing & Searching Books:**
  * Go to the **Books** screen to view the library catalog.
  * Use the search bar and filter options (Title, Author, ISBN, Category) to find specific books.
* **Borrowing a Book:**
  * Click the **"Borrow"** button next to an available book.
  * Confirm the borrow action. The due date is automatically set to 14 days from the borrow date.
* **Tracking Loans:**
  * Navigate to the **Loans** screen to view your active and past book borrowings.  
## Live Backend Features and Seed Data  
- **Authentication and Session Management:** Users log in via AuthService with active session tracking via SessionManager.  
- **Seed Data:** On startup, SeedDataInitializer populates initial sample users, members, books, and loans for immediate testing and demonstration.  
- **Live Dashboard and Modules:** Dashboard statistics, member management, book catalog, and loan checkout/return workflows are connected to live database repositories and refresh automatically. 
  
## Sign-Up, Linked Members, and Loan Rules  
- **Account Creation and Login:** New users can register via SignUpView, select an available linked member ID, and sign in through LoginView; deactivated student member accounts are blocked from logging in.  
- **Loan Rules:** See docs/loan-rules.md for borrowing and loan policy details. 
  
- **Approval Status:** Newly registered student accounts start inactive and await admin approval before signing in. 
  
- **Account Requirements:** Usernames require at least 3 characters, passwords require at least 8 characters, and emails and usernames must be unique. 
