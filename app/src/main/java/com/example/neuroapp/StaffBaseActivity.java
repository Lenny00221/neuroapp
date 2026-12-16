package com.example.neuroapp;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * Base for Doctor and Nurse dashboards. It is the single place that enforces hospital scope:
 * - loads users/{uid} on every start,
 * - shows "Doctor • Hospital" in the header,
 * - refuses to attach ANY data listener unless the account is admin-verified and has a hospitalId.
 * Subclasses read {@link #me}.hospitalId in startListeners() and always query by it.
 * (Firestore security rules repeat the same checks on the server: see firestore.rules.)
 *
 * Layout contract: the layout must contain layout_header, a TextView @id/tvPending and a
 * container @id/contentRoot.
 */
public abstract class StaffBaseActivity extends AppCompatActivity {

    protected FirebaseFirestore db;
    protected String uid;
    protected Staff me;

    private final List<ListenerRegistration> regs = new ArrayList<>();
    private boolean started;

    protected abstract int layoutId();
    /** "Dr. Lenny" or "Nurse Lenny" from the plain name. */
    protected abstract String titleFor(String name);
    protected abstract String roleName();
    /** Called only when the staff member is verified and assigned to a hospital. */
    protected abstract void startListeners();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(layoutId());
        db = FirebaseFirestore.getInstance();
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) {
            Nav.logout(this);
            return;
        }
        uid = u.getUid();
        Nav.bindHeader(this, "", roleName() + " dashboard • " + Nav.today());
        Nav.setHeaderTitle(this, titleFor(Nav.displayName(u)));
        findViewById(R.id.contentRoot).setVisibility(View.GONE);
    }

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        if (uid == null) return;
        Staff.load(db, uid, s -> {
            if (!started) return;
            if (s == null) {
                lock("Could not load your profile. Check your connection and reopen the app.");
                return;
            }
            me = s;
            String name = s.name.isEmpty() ? Nav.displayName(FirebaseAuth.getInstance().getCurrentUser()) : s.name;
            Nav.setHeaderTitle(this, titleFor(name)
                    + (s.hospitalName.isEmpty() ? "" : " • " + s.hospitalName));
            if (!s.verified) {
                lock("Your account is awaiting verification by an administrator. "
                        + "Hospital patient records stay locked until you are verified.");
            } else if (s.hospitalId.isEmpty()) {
                lock("No hospital is assigned to your account yet. Please contact an administrator.");
            } else {
                findViewById(R.id.tvPending).setVisibility(View.GONE);
                findViewById(R.id.contentRoot).setVisibility(View.VISIBLE);
                detach();
                startListeners();
            }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        started = false;
        detach();
    }

    private void lock(String message) {
        detach();
        findViewById(R.id.contentRoot).setVisibility(View.GONE);
        TextView t = findViewById(R.id.tvPending);
        t.setText(message);
        t.setVisibility(View.VISIBLE);
    }

    protected void listen(Query q, EventListener<QuerySnapshot> l) {
        regs.add(q.addSnapshotListener(l));
    }

    private void detach() {
        for (ListenerRegistration r : regs) r.remove();
        regs.clear();
    }

    protected void toastError(Exception e) {
        Toast.makeText(this, "Could not load data: " + (e == null ? "" : e.getMessage()),
                Toast.LENGTH_LONG).show();
    }
}
