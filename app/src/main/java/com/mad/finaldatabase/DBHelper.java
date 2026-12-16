package com.mad.finaldatabase;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

public class DBHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "membership_app.db";
    private static final int DATABASE_VERSION = 1;

    public DBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE memberships (" +
                "membership_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL UNIQUE, " +
                "discount_percent INTEGER NOT NULL, " +
                "benefit TEXT, " +
                "CHECK(discount_percent >= 0 AND discount_percent <= 100))");

        db.execSQL("CREATE TABLE users (" +
                "user_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "full_name TEXT NOT NULL, " +
                "email TEXT NOT NULL COLLATE NOCASE UNIQUE, " +
                "password_hash TEXT NOT NULL, " +
                "password_salt TEXT NOT NULL, " +
                "role TEXT NOT NULL, " +
                "membership_id INTEGER, " +
                "FOREIGN KEY(membership_id) REFERENCES memberships(membership_id) ON DELETE SET NULL)");

        db.execSQL("CREATE TABLE products (" +
                "product_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "price INTEGER NOT NULL, " +
                "CHECK(price >= 0))");

        insertProduct(db, "Notebook", 25000);
        insertProduct(db, "Backpack", 250000);
        insertProduct(db, "Water Bottle", 85000);
        insertProduct(db, "Wireless Mouse", 150000);
        insertProduct(db, "Headphones", 400000);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS users");
        db.execSQL("DROP TABLE IF EXISTS memberships");
        db.execSQL("DROP TABLE IF EXISTS products");
        onCreate(db);
    }

    private void insertProduct(SQLiteDatabase db, String name, int price) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("price", price);
        db.insert("products", null, values);
    }

    // =========================
    // MEMBERSHIP
    // =========================

    public long addMembership(String name, int discountPercent, String benefit) {

        if (name == null || name.trim().isEmpty()
                || discountPercent < 0 || discountPercent > 100) {
            return -1;
        }

        ContentValues values = new ContentValues();
        values.put("name", name.trim());
        values.put("discount_percent", discountPercent);
        values.put("benefit", benefit == null ? "" : benefit.trim());

        return getWritableDatabase().insert("memberships", null, values);
    }

    public List<Membership> getAllMemberships() {

        List<Membership> result = new ArrayList<>();

        Cursor c = getReadableDatabase().query(
                "memberships", null, null, null, null, null,
                "discount_percent ASC");

        try {
            while (c.moveToNext()) {
                result.add(new Membership(
                        c.getLong(c.getColumnIndexOrThrow("membership_id")),
                        c.getString(c.getColumnIndexOrThrow("name")),
                        c.getInt(c.getColumnIndexOrThrow("discount_percent")),
                        c.getString(c.getColumnIndexOrThrow("benefit"))));
            }
        } finally {
            c.close();
        }

        return result;
    }

    // =========================
    // USER
    // =========================

    public boolean emailExists(String email) {

        Cursor c = getReadableDatabase().query(
                "users", new String[]{"user_id"},
                "email = ?", new String[]{email.trim()},
                null, null, null);

        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    // role: "admin" atau "customer". membershipId null = non-member.
    public long registerUser(String fullName, String email, String password,
                             String role, Long membershipId) {

        if (fullName == null || fullName.trim().isEmpty()
                || email == null || email.trim().isEmpty()
                || password == null || password.length() < 6
                || role == null) {
            return -1;
        }

        String salt = createSalt();

        ContentValues values = new ContentValues();
        values.put("full_name", fullName.trim());
        values.put("email", email.trim().toLowerCase());
        values.put("password_salt", salt);
        values.put("password_hash", hash(salt, password));
        values.put("role", role);

        if (membershipId == null) {
            values.putNull("membership_id");
        } else {
            values.put("membership_id", membershipId);
        }

        return getWritableDatabase().insert("users", null, values);
    }

    // Mengembalikan user_id kalau cocok, atau -1 kalau salah.
    public long loginUser(String email, String password) {

        if (email == null || password == null) {
            return -1;
        }

        Cursor c = getReadableDatabase().query(
                "users",
                new String[]{"user_id", "password_hash", "password_salt"},
                "email = ?", new String[]{email.trim()},
                null, null, null);

        try {
            if (!c.moveToFirst()) {
                return -1;
            }

            long id = c.getLong(0);
            String savedHash = c.getString(1);
            String salt = c.getString(2);

            return savedHash.equals(hash(salt, password)) ? id : -1;

        } finally {
            c.close();
        }
    }

    // Data profil beserta membership-nya.
    public User getUserProfile(long userId) {

        Cursor c = getReadableDatabase().rawQuery(
                "SELECT u.user_id, u.full_name, u.email, u.role, " +
                        "u.membership_id, m.name, m.discount_percent, m.benefit " +
                        "FROM users u " +
                        "LEFT JOIN memberships m ON m.membership_id = u.membership_id " +
                        "WHERE u.user_id = ?",
                new String[]{String.valueOf(userId)});

        try {
            if (!c.moveToFirst()) {
                return null;
            }

            return new User(
                    c.getLong(0),
                    c.getString(1),
                    c.getString(2),
                    c.getString(3),
                    c.isNull(4) ? null : c.getLong(4),
                    c.getString(5),
                    c.isNull(6) ? 0 : c.getInt(6),
                    c.getString(7));

        } finally {
            c.close();
        }
    }

    // =========================
    // PRODUK
    // =========================

    public List<Product> getAllProducts() {

        List<Product> result = new ArrayList<>();

        Cursor c = getReadableDatabase().query(
                "products", null, null, null, null, null, "name ASC");

        try {
            while (c.moveToNext()) {
                result.add(new Product(
                        c.getLong(c.getColumnIndexOrThrow("product_id")),
                        c.getString(c.getColumnIndexOrThrow("name")),
                        c.getInt(c.getColumnIndexOrThrow("price"))));
            }
        } finally {
            c.close();
        }

        return result;
    }

    // =========================
    // KELAS DATA
    // =========================

    public static class Membership {
        public final long id;
        public final String name;
        public final int discountPercent;
        public final String benefit;

        public Membership(long id, String name, int discountPercent, String benefit) {
            this.id = id;
            this.name = name;
            this.discountPercent = discountPercent;
            this.benefit = benefit;
        }
    }

    public static class User {
        public final long id;
        public final String fullName;
        public final String email;
        public final String role;
        public final Long membershipId;
        public final String membershipName;
        public final int discountPercent;
        public final String benefit;

        public User(long id, String fullName, String email, String role,
                    Long membershipId, String membershipName,
                    int discountPercent, String benefit) {
            this.id = id;
            this.fullName = fullName;
            this.email = email;
            this.role = role;
            this.membershipId = membershipId;
            this.membershipName = membershipName;
            this.discountPercent = discountPercent;
            this.benefit = benefit;
        }
    }

    public static class Product {
        public final long id;
        public final String name;
        public final int price;

        public Product(long id, String name, int price) {
            this.id = id;
            this.name = name;
            this.price = price;
        }
    }

    // =========================
    // PENGAMAN KATA SANDI
    // =========================

    private String createSalt() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return toHex(bytes);
    }

    private String hash(String salt, String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] result = digest.digest(
                    (salt + password).getBytes(StandardCharsets.UTF_8));
            return toHex(result);
        } catch (Exception e) {
            return "";
        }
    }

    private String toHex(byte[] bytes) {
        StringBuilder out = new StringBuilder();
        for (byte b : bytes) {
            out.append(String.format("%02x", b));
        }
        return out.toString();
    }
}