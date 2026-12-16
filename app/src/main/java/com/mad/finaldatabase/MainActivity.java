package com.mad.finaldatabase;

import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int NAVY = Color.rgb(38, 61, 115);
    private static final int RED = Color.rgb(230, 41, 53);

    private DBHelper db;
    private FrameLayout root;
    private String screen = "login";
    private long userId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = new DBHelper(this);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.WHITE);
        setContentView(root);

        // Beri jarak dari bilah status (jam dan baterai)
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        // Tombol back
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (screen.equals("register")) {
                    showLogin();
                } else if (screen.equals("addMembership")) {
                    showAdminHome();
                } else {
                    finish();
                }
            }
        });

        showLogin();
    }

    // =====================================================
    // 1. LOGIN
    // =====================================================

    private void showLogin() {
        screen = "login";
        userId = -1;

        LinearLayout page = newPage();

        page.addView(title("Membership Store"));
        page.addView(subtitle("Login to continue"));

        EditText edtEmail = input("Email",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText edtPassword = input("Password",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        page.addView(edtEmail);
        page.addView(edtPassword);

        page.addView(button("Login", () -> {
            String email = edtEmail.getText().toString().trim();
            String password = edtPassword.getText().toString();

            if (email.isEmpty() || password.isEmpty()) {
                toast("Please enter your email and password.");
                return;
            }

            long id = db.loginUser(email, password);

            if (id == -1) {
                toast("Invalid email or password.");
                return;
            }

            userId = id;
            DBHelper.User user = db.getUserProfile(id);

            if (user != null && "admin".equalsIgnoreCase(user.role)) {
                showAdminHome();
            } else {
                showCustomerHome();
            }
        }));

        page.addView(link("Don't have an account? Register", this::showRegister));

        show(page);
    }

    // =====================================================
    // 2. REGISTER (ADMIN ATAU CUSTOMER)
    // =====================================================

    private void showRegister() {
        screen = "register";

        LinearLayout page = newPage();

        page.addView(title("Create Account"));

        EditText edtName = input("Full name",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        EditText edtEmail = input("Email",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText edtPassword = input("Password (min. 6 characters)",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        page.addView(edtName);
        page.addView(edtEmail);
        page.addView(edtPassword);

        page.addView(label("Register as"));

        RadioGroup rgRole = new RadioGroup(this);
        rgRole.setOrientation(RadioGroup.HORIZONTAL);

        RadioButton rbCustomer = new RadioButton(this);
        rbCustomer.setText("Customer");
        rbCustomer.setId(View.generateViewId());

        RadioButton rbAdmin = new RadioButton(this);
        rbAdmin.setText("Admin");
        rbAdmin.setId(View.generateViewId());

        rgRole.addView(rbCustomer);
        rgRole.addView(rbAdmin);
        rbCustomer.setChecked(true);
        page.addView(rgRole);

        // Pilihan membership (hanya untuk customer)
        LinearLayout membershipBox = new LinearLayout(this);
        membershipBox.setOrientation(LinearLayout.VERTICAL);
        membershipBox.addView(label("Membership"));

        List<String> labels = new ArrayList<>();
        List<Long> membershipIds = new ArrayList<>();

        labels.add("Non-member");
        membershipIds.add(null);

        for (DBHelper.Membership m : db.getAllMemberships()) {
            labels.add(m.name + " (" + m.discountPercent + "% discount)");
            membershipIds.add(m.id);
        }

        Spinner spnMembership = new Spinner(this);
        spnMembership.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, labels));
        membershipBox.addView(spnMembership);
        page.addView(membershipBox);

        rgRole.setOnCheckedChangeListener((group, checkedId) ->
                membershipBox.setVisibility(
                        checkedId == rbCustomer.getId() ? View.VISIBLE : View.GONE));

        page.addView(button("Register", () -> {
            String name = edtName.getText().toString().trim();
            String email = edtEmail.getText().toString().trim().toLowerCase();
            String password = edtPassword.getText().toString();

            if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
                toast("Please fill in all fields.");
                return;
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                toast("Please enter a valid email.");
                return;
            }

            if (password.length() < 6) {
                toast("Password must be at least 6 characters.");
                return;
            }

            if (db.emailExists(email)) {
                toast("This email is already registered.");
                return;
            }

            boolean isAdmin = rgRole.getCheckedRadioButtonId() == rbAdmin.getId();

            Long membershipId = isAdmin
                    ? null
                    : membershipIds.get(spnMembership.getSelectedItemPosition());

            long id = db.registerUser(name, email, password,
                    isAdmin ? "admin" : "customer", membershipId);

            if (id == -1) {
                toast("Registration failed. Please try again.");
                return;
            }

            toast("Registration successful. Please login.");
            showLogin();
        }));

        page.addView(link("Already have an account? Login", this::showLogin));

        show(page);
    }

    // =====================================================
    // 3. ADMIN: DASBOR DAN DAFTAR MEMBERSHIP
    // =====================================================

    private void showAdminHome() {
        screen = "adminHome";

        LinearLayout page = newPage();

        DBHelper.User admin = db.getUserProfile(userId);
        page.addView(title("Admin Dashboard"));
        page.addView(subtitle("Welcome, " + (admin == null ? "Admin" : admin.fullName)));

        page.addView(button("+ Add Membership", this::showAddMembership));

        page.addView(sectionTitle("Membership List"));

        List<DBHelper.Membership> memberships = db.getAllMemberships();

        if (memberships.isEmpty()) {
            page.addView(subtitle("No membership yet. Tap \"Add Membership\" to create one."));
        }

        for (DBHelper.Membership m : memberships) {
            LinearLayout card = card();
            card.addView(boldText(m.name, 17));
            card.addView(plainText("Discount: " + m.discountPercent + "%"));
            card.addView(plainText("Benefit: "
                    + (m.benefit == null || m.benefit.isEmpty() ? "-" : m.benefit)));
            page.addView(card);
        }

        page.addView(button("Logout", this::showLogin));

        show(page);
    }

    // =====================================================
    // 4. ADMIN: TAMBAH MEMBERSHIP
    // =====================================================

    private void showAddMembership() {
        screen = "addMembership";

        LinearLayout page = newPage();

        page.addView(title("Add Membership"));

        EditText edtName = input("Membership type (e.g. Silver, Gold)",
                InputType.TYPE_CLASS_TEXT);
        EditText edtDiscount = input("Discount (%)", InputType.TYPE_CLASS_NUMBER);
        EditText edtBenefit = input("Benefit",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        edtBenefit.setMinLines(3);
        edtBenefit.setGravity(Gravity.TOP);

        page.addView(edtName);
        page.addView(edtDiscount);
        page.addView(edtBenefit);

        page.addView(button("Save", () -> {
            String name = edtName.getText().toString().trim();
            String discountText = edtDiscount.getText().toString().trim();
            String benefit = edtBenefit.getText().toString().trim();

            if (name.isEmpty() || discountText.isEmpty()) {
                toast("Membership type and discount are required.");
                return;
            }

            int discount;
            try {
                discount = Integer.parseInt(discountText);
            } catch (NumberFormatException e) {
                toast("Discount must be a number.");
                return;
            }

            if (discount < 0 || discount > 100) {
                toast("Discount must be between 0 and 100.");
                return;
            }

            long id = db.addMembership(name, discount, benefit);

            if (id == -1) {
                toast("Failed to save. The membership name may already exist.");
                return;
            }

            toast("Membership added.");
            showAdminHome();
        }));

        page.addView(link("Cancel", this::showAdminHome));

        show(page);
    }

    // =====================================================
    // 5. CUSTOMER: PROFIL DAN DAFTAR PRODUK
    // =====================================================

    private void showCustomerHome() {
        screen = "customerHome";

        LinearLayout page = newPage();

        DBHelper.User user = db.getUserProfile(userId);

        if (user == null) {
            showLogin();
            return;
        }

        boolean isMember = user.membershipId != null;

        // ----- Profil -----
        page.addView(title("My Profile"));

        LinearLayout profile = card();
        profile.addView(boldText(user.fullName, 18));
        profile.addView(plainText("Email: " + user.email));
        profile.addView(plainText("Membership: "
                + (isMember ? user.membershipName : "Non-member")));

        if (isMember) {
            profile.addView(plainText("Discount: " + user.discountPercent + "%"));
            profile.addView(plainText("Benefit: "
                    + (user.benefit == null || user.benefit.isEmpty() ? "-" : user.benefit)));
        }

        page.addView(profile);

        // ----- Produk -----
        page.addView(sectionTitle("Products"));

        if (!isMember) {
            page.addView(subtitle("Register as a member to get special prices."));
        }

        for (DBHelper.Product product : db.getAllProducts()) {
            LinearLayout card = card();
            card.addView(boldText(product.name, 16));

            TextView normal = plainText(rupiah(product.price));

            if (isMember) {
                // Harga normal dicoret, harga member ditampilkan
                normal.setPaintFlags(normal.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                normal.setTextColor(Color.GRAY);
                card.addView(normal);

                int memberPrice = (int) Math.round(
                        product.price * (100 - user.discountPercent) / 100.0);

                TextView special = boldText(
                        "Member price: " + rupiah(memberPrice), 16);
                special.setTextColor(RED);
                card.addView(special);

                card.addView(plainText(user.membershipName + " - "
                        + user.discountPercent + "% off"));
            } else {
                TextView price = boldText(rupiah(product.price), 16);
                price.setTextColor(NAVY);
                card.addView(price);
            }

            page.addView(card);
        }

        page.addView(button("Logout", this::showLogin));

        show(page);
    }

    // =====================================================
    // ALAT BANTU TAMPILAN
    // =====================================================

    private void show(LinearLayout page) {
        root.removeAllViews();

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(page);

        root.addView(scroll, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private LinearLayout newPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(24), dp(24), dp(24), dp(24));
        return page;
    }

    private LinearLayout.LayoutParams params(int topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(topDp), 0, 0);
        return p;
    }

    private TextView title(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(28);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(NAVY);
        t.setLayoutParams(params(8));
        return t;
    }

    private TextView subtitle(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14);
        t.setTextColor(Color.GRAY);
        t.setLayoutParams(params(4));
        return t;
    }

    private TextView sectionTitle(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(20);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(NAVY);
        t.setLayoutParams(params(24));
        return t;
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14);
        t.setTypeface(null, Typeface.BOLD);
        t.setLayoutParams(params(16));
        return t;
    }

    private TextView boldText(String text, int sizeSp) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sizeSp);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(NAVY);
        t.setLayoutParams(params(2));
        return t;
    }

    private TextView plainText(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14);
        t.setTextColor(Color.DKGRAY);
        t.setLayoutParams(params(2));
        return t;
    }

    private EditText input(String hint, int inputType) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(inputType);
        e.setLayoutParams(params(8));
        return e;
    }

    private Button button(String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(v -> action.run());
        b.setLayoutParams(params(20));
        return b;
    }

    private TextView link(String text, Runnable action) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(NAVY);
        t.setTypeface(null, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(12), dp(12), dp(12), dp(12));
        t.setOnClickListener(v -> action.run());
        t.setLayoutParams(params(8));
        return t;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(14), dp(16), dp(14));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(247, 248, 251));
        bg.setStroke(dp(1), Color.rgb(222, 226, 235));
        bg.setCornerRadius(dp(12));
        c.setBackground(bg);

        c.setLayoutParams(params(12));
        return c;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private String rupiah(int amount) {
        return NumberFormat.getCurrencyInstance(new Locale("id", "ID")).format(amount);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) db.close();
    }
}