# Membership Store (Case 3)

An Android application built with **Java** and a **SQLite** database. The admin manages membership types, while customers register as a member or non-member and see product prices that depend on their membership.

All screens are built in Java code, so the project has no XML layout files.

## Features

### Admin
- Register an admin account
- Log in
- Add a membership (membership type, discount percentage, benefit)
- View the list of memberships

### Customer
- Register and choose a membership type or Non-member
- Log in
- View the customer profile (name, email, membership, discount, benefit)
- View the product list with prices based on membership:
  - **Member:** normal price (crossed out) and special member price
  - **Non-member:** normal price only

## Member Price Calculation

The member price is not stored in the database. It is calculated when displayed:

```
member price = normal price - (normal price x discount / 100)
```

Example with a Gold membership (20% discount):

| Product | Normal price | Member price |
|---|---|---|
| Notebook | Rp25.000 | Rp20.000 |
| Backpack | Rp250.000 | Rp200.000 |
| Headphones | Rp400.000 | Rp320.000 |

## Project Structure

| File | Role |
|---|---|
| `DBHelper.java` | Data logic. Creates the tables and provides every function that saves and reads data |
| `MainActivity.java` | Screen and flow logic. Builds every screen and controls how they work |
| `AndroidManifest.xml` | Registers the main screen of the app |
| `themes.xml` | Defines the colors and theme |

## Database

| Table | Contents | Relationship |
|---|---|---|
| `memberships` | Membership type, discount percentage, benefit | Used by `users` |
| `users` | Name, email, hashed password, role (admin or customer), membership | Linked to `memberships` through `membership_id` |
| `products` | Product name and normal price | Standalone |

A non-member customer has an empty `membership_id`. The product table is filled with sample data the first time the database is created.

## Screens and Their Logic

| Screen | Method in `MainActivity` | Data methods in `DBHelper` |
|---|---|---|
| Login | `showLogin` | `loginUser`, `getUserProfile` |
| Register (admin or customer) | `showRegister` | `registerUser`, `emailExists`, `getAllMemberships` |
| Admin dashboard | `showAdminHome` | `getUserProfile`, `getAllMemberships` |
| Add membership | `showAddMembership` | `addMembership` |
| Customer profile and products | `showCustomerHome` | `getUserProfile`, `getAllProducts` |

## Security

- Passwords are never stored as plain text. They are hashed with SHA-256 and a random salt.
- The email format is validated, and duplicate emails are rejected.
- Discounts are limited to 0 to 100 percent, both in the screen logic and in the database.
- The user's role decides which screen opens after login.

## Requirements

- Android Studio
- Minimum SDK 23, target SDK 35
- Java 11

## How to Run

1. Clone the repository:
   ```
   git clone https://github.com/YOUR-USERNAME/FinalDatabase.git
   ```
2. Open the project in Android Studio.
3. Click **Sync Project with Gradle Files** and wait until it finishes.
4. Select an emulator or a connected device.
5. Click **Run**.

## How to Test

1. Register as **Admin**, then log in.
2. Tap **+ Add Membership** and create `Gold` with a 20% discount and `Silver` with a 10% discount.
3. Log out, then register a **Customer** and select Gold.
4. Log in as that customer. The profile shows the membership, and each product shows the normal price and the member price.
5. Register another customer as **Non-member**. Only normal prices are shown.

## Limitations

- Admin registration is open to anyone, as the case requires. In a real application it would usually be restricted with a special code.
- The admin cannot manage products yet. The product list is sample data.

## Author

Neyra
