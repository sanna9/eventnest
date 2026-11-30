package com.example.eventnest.ui.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.eventnest.R;
import com.example.eventnest.data.dao.NotificationDao;
import com.example.eventnest.data.database.AppDatabase;
import com.example.eventnest.data.entity.Event;
import com.example.eventnest.data.entity.Notification;
import com.example.eventnest.databinding.FragmentNotificationsBinding;
import com.example.eventnest.ui.adapters.NotificationAdapter;
import com.example.eventnest.ui.shared.EventDetailsActivity;
import com.example.eventnest.util.AppExecutors;
import com.example.eventnest.util.SessionManager;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NotificationsFragment extends Fragment {

    private FragmentNotificationsBinding binding;
    private AppDatabase db;
    private SessionManager session;
    private NotificationAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNotificationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db = AppDatabase.getInstance(requireContext());
        session = new SessionManager(requireContext());

        adapter = new NotificationAdapter(notification -> openEvent(notification));

        binding.recyclerNotifications.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerNotifications.setAdapter(adapter);
    }

    // Reload every time the tab becomes visible, so new messages show up
    @Override
    public void onResume() {
        super.onResume();
        loadNotifications();
    }

    private void loadNotifications() {
        FragmentNotificationsBinding requestBinding = binding;
        int studentId = session.getUserId();

        AppExecutors.run(() -> {
            try {
                NotificationDao dao = db.notificationDao();

                // student's messages (newest first).
                List<Notification> notifications = dao.getNotificationsByStudent(studentId);

                // create a hash map with id as key and title as value
                Map<Integer, String> titles = new HashMap<>();
                for (Event event : dao.getEventsOfNotifications(studentId)) {
                    titles.put(event.getEventID(), event.getTitle());
                }

                // update the screen.
                AppExecutors.runOnMain(() -> showNotifications(requestBinding, notifications, titles));
            } catch (Exception e) {
                AppExecutors.runOnMain(() -> showError(requestBinding));
            }
        });
    }

    private void showNotifications(FragmentNotificationsBinding requestBinding,
                                   List<Notification> notifications,
                                   Map<Integer, String> titles) {
        // The view may have been destroyed while the database was loading.
        if (binding == null || binding != requestBinding) return;

        adapter.setItems(notifications, titles);
        binding.textEmpty.setVisibility(notifications.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showError(FragmentNotificationsBinding requestBinding) {
        if (binding == null || binding != requestBinding) return;
        Toast.makeText(requireContext(), R.string.error_database_operation, Toast.LENGTH_LONG).show();
    }

    /**
     * To event's detail
     * @param notification
     */
    private void openEvent(Notification notification) {
        Intent intent = new Intent(requireContext(), EventDetailsActivity.class);
        intent.putExtra(EventDetailsActivity.EXTRA_EVENT_ID, notification.getEventID());
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        binding.recyclerNotifications.setAdapter(null);
        binding = null;
        adapter = null;
        super.onDestroyView();
    }
}