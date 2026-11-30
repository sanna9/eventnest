package com.example.eventnest.ui.student;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.eventnest.R;
import com.example.eventnest.data.database.AppDatabase;
import com.example.eventnest.data.entity.Notification;
import com.example.eventnest.data.model.Role;
import com.example.eventnest.databinding.ActivityStudentDashboardBinding;
import com.example.eventnest.ui.auth.LoginActivity;
import com.example.eventnest.util.AppExecutors;
import com.example.eventnest.util.NotificationHelper;
import com.example.eventnest.util.SessionManager;
import com.example.eventnest.util.UiUtils;

import java.util.List;

public class StudentDashboardActivity extends AppCompatActivity {

    private ActivityStudentDashboardBinding binding;
    private SessionManager session;
    private SharedPreferences notificationPreferences;

    private ActivityResultLauncher<String> permissionLauncher;

    /**
     * Checks student access, connects navigation and prepares notifications.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
      

        // Only a signed-in student may access this screen.
        if (!session.isLoggedIn()
                || session.getRole() != Role.STUDENT) {
            returnToLogin();
            return;
        }

        EdgeToEdge.enable(this);

        binding = ActivityStudentDashboardBinding.inflate(
                getLayoutInflater()
        );
        setContentView(binding.getRoot());

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            UiUtils.applySystemBarPadding(binding.getRoot());
        }

        notificationPreferences = getSharedPreferences(
                "eventnest_notification_display",
                MODE_PRIVATE
        );

        NotificationHelper.createChannel(this);

        // Request permission using the same approach as the class sample.
        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        loadNewNotifications();
                    } else {
                        Toast.makeText(
                                this,
                                R.string.notification_permission_denied,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );

        binding.toolbar.inflateMenu(R.menu.menu_student_toolbar);

        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                return true;
            }

            return false;
        });

        binding.bottomNav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });

        if (savedInstanceState == null) {
            binding.bottomNav.setSelectedItemId(R.id.nav_events);
        } else {
            binding.toolbar.setTitle(
                    titleFor(binding.bottomNav.getSelectedItemId())
            );
        }

        // Back from another tab returns to Events.
        // Back from Events leaves the Activity.
        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (binding.bottomNav.getSelectedItemId()
                                != R.id.nav_events) {
                            binding.bottomNav.setSelectedItemId(
                                    R.id.nav_events
                            );
                        } else {
                            setEnabled(false);
                            getOnBackPressedDispatcher().onBackPressed();
                        }
                    }
                }
        );

        checkNotificationPermission();
    }

    /**
     * Requests notification permission on Android 13 and newer.
     * Android 26–32 does not require this runtime permission.
     */
    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                permissionLauncher.launch(
                        Manifest.permission.POST_NOTIFICATIONS
                );
                return;
            }
        }

        loadNewNotifications();
    }

    /**
     * Reads this student's Room messages on the background thread.
     * Remembers the highest displayed ID separately for each student.
     */
    private void loadNewNotifications() {
        int studentID = session.getUserId();
        String preferenceKey = "last_notification_" + studentID;

        int lastDisplayedID = notificationPreferences.getInt(
                preferenceKey,
                0
        );

        AppDatabase db = AppDatabase.getInstance(this);

        AppExecutors.run(() -> {
            List<Notification> messages = db.notificationDao()
                    .getNotificationsByStudent(studentID);

            AppExecutors.runOnMain(() -> {
                if (isFinishing()
                        || isDestroyed()
                        || !session.isLoggedIn()
                        || session.getRole() != Role.STUDENT
                        || session.getUserId() != studentID) {
                    return;
                }

                int newestDisplayedID = lastDisplayedID;

                // DAO returns newest first. Post older messages first.
                for (int i = messages.size() - 1; i >= 0; i--) {
                    Notification message = messages.get(i);

                    if (message.getNotificationID() > lastDisplayedID) {
                        boolean displayed = showNotification(message);

                        if (!displayed) {
                            break;
                        }

                        newestDisplayedID = Math.max(
                                newestDisplayedID,
                                message.getNotificationID()
                        );
                    }
                }

                notificationPreferences.edit()
                        .putInt(preferenceKey, newestDisplayedID)
                        .apply();
            });
        });
    }

    /**
     * Builds and posts a phone notification like the professor's sample.
     * Returns false if notifications are not currently permitted.
     */
    private boolean showNotification(Notification message) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED) {
            return false;
        }

        NotificationManagerCompat manager =
                NotificationManagerCompat.from(this);

        if (!manager.areNotificationsEnabled()) {
            return false;
        }

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(
                        this,
                        NotificationHelper.CHANNEL_ID
                )
                        .setSmallIcon(
                                android.R.drawable.ic_menu_info_details
                        )
                        .setContentTitle(
                                getString(R.string.app_name)
                        )
                        .setContentText(message.getMessage())
                        .setStyle(
                                new NotificationCompat.BigTextStyle()
                                        .bigText(message.getMessage())
                        )
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setAutoCancel(true);

        // Each database message uses its own notification ID.
        manager.notify(
                message.getNotificationID(),
                builder.build()
        );

        return true;
    }

    /**
     * Switches tabs using the existing student navigation.
     */
    private void showTab(int itemId) {
        int titleRes = titleFor(itemId);
        Fragment fragment;

        if (itemId == R.id.nav_events) {
            fragment = new AvailableEventsFragment();
        } else if (itemId == R.id.nav_history){
            fragment = new RegistrationHistoryFragment();
        } else if (itemId == R.id.nav_registrations){
            fragment = new MyRegistrationFragment();
        } else {
            // Keep the existing placeholders until the screens are connected.
            fragment = StudentPlaceholderFragment.newInstance(
                    getString(titleRes)
            );
            fragment = new NotificationsFragment();
        }

        binding.toolbar.setTitle(titleRes);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.studentFragmentContainer, fragment)
                .commit();
    }

    /**
     * Returns the toolbar title for the selected tab.
     */
    private int titleFor(int itemId) {
        if (itemId == R.id.nav_registrations) {
            return R.string.title_my_registrations;
        }

        if (itemId == R.id.nav_history) {
            return R.string.title_registration_history;
        }

        if (itemId == R.id.nav_notifications) {
            return R.string.title_notifications;
        }

        return R.string.title_available_events;
    }

    /**
     * Clears navigation history and returns to Login.
     */
    private void returnToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);

        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}