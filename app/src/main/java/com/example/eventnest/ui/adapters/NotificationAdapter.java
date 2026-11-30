package com.example.eventnest.ui.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eventnest.R;
import com.example.eventnest.data.entity.Notification;
import com.example.eventnest.databinding.ItemNotificationBinding;
import com.example.eventnest.util.DateUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NotificationAdapter
        extends RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClick(Notification notification);
    }

    private final OnNotificationClickListener listener;

    private List<Notification> notifications = new ArrayList<>();
    // get event title by id cause notification only store eventId
    private Map<Integer, String> eventTitles = new HashMap<>();

    public NotificationAdapter(OnNotificationClickListener listener) {
        this.listener = listener;
    }

    /** Call on the main thread after loading from Room. */
    public void setItems(List<Notification> notifications, Map<Integer, String> eventTitles) {
        this.notifications = notifications;
        this.eventTitles = eventTitles;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemNotificationBinding binding = ItemNotificationBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new NotificationViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        Notification notification = notifications.get(position);
        ItemNotificationBinding b = holder.binding;

        String title = eventTitles.get(notification.getEventID());
        if (title == null) {
            title = holder.itemView.getContext().getString(R.string.notification_unknown_event);
        }

        b.textEventTitle.setText(title);
        b.textMessage.setText(notification.getMessage());
        b.textSentDate.setText(DateUtils.displayDate(notification.getSentDate()));

        b.getRoot().setOnClickListener(v -> listener.onNotificationClick(notification));
    }

    @Override
    public int getItemCount() {
        return notifications.size();
    }

    public static class NotificationViewHolder extends RecyclerView.ViewHolder {
        final ItemNotificationBinding binding;

        public NotificationViewHolder(ItemNotificationBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}