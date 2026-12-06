/*
 * Projet : HabitFlow
 * Fichier : HabitAdapter.java
 * Description : ArrayAdapter personnalisé qui affiche chaque habitude dans une
 *               ligne item_habit.xml (CheckBox « fait », icône, objectif,
 *               série, bouton « ⋮ »)
 * Responsable(s) :
 * - CHAFIQ Oussama
 */
package com.emsi.habitflow.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.emsi.habitflow.R;
import com.emsi.habitflow.model.Habit;
import com.emsi.habitflow.util.HabitUi;

import java.util.List;

public class HabitAdapter extends ArrayAdapter<Habit> {

    /** Actions de la ligne transmises à l'activité. */
    public interface Listener {
        /** La CheckBox « fait » a été cochée / décochée. */
        void onDoneChanged(Habit habit, boolean done);

        /** Le bouton « ⋮ » a été cliqué : l'activité ouvre le PopupMenu. */
        void onMoreClicked(Habit habit, View anchor);
    }

    private final LayoutInflater inflater;
    private final Listener listener;

    public HabitAdapter(@NonNull Context context, @NonNull List<Habit> habits, @NonNull Listener listener) {
        super(context, R.layout.item_habit, habits);
        this.inflater = LayoutInflater.from(context);
        this.listener = listener;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        // Patron ViewHolder : on réutilise (recycle) les lignes déjà créées
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_habit, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Habit habit = getItem(position);
        if (habit == null) {
            return convertView;
        }
        Context context = getContext();

        holder.root.setBackgroundResource(habit.isDoneToday() ? R.drawable.bg_card_done : R.drawable.bg_card);
        holder.imageCategory.setImageResource(HabitUi.categoryIcon(habit));
        holder.textName.setText(habit.getName());
        holder.textTarget.setText(HabitUi.targetLabel(context, habit));
        String details = habit.isScheduledToday()
                ? context.getString(R.string.format_category_frequency,
                        HabitUi.frequencyLabel(context, habit), HabitUi.reminderLabel(context, habit))
                : context.getString(R.string.format_category_frequency,
                        HabitUi.frequencyLabel(context, habit), context.getString(R.string.habit_not_today));
        holder.textDetails.setText(details);
        holder.textStreak.setText(String.valueOf(habit.getCurrentStreak()));

        // Vue recyclée : on retire l'ancien écouteur AVANT setChecked(), sinon
        // l'écouteur de la ligne précédente serait déclenché pour cette habitude.
        holder.checkDone.setOnCheckedChangeListener(null);
        holder.checkDone.setChecked(habit.isDoneToday());
        holder.checkDone.setOnCheckedChangeListener((button, isChecked) ->
                listener.onDoneChanged(habit, isChecked));

        holder.buttonMore.setOnClickListener(v -> listener.onMoreClicked(habit, v));
        return convertView;
    }

    /** Références vers les vues d'une ligne (évite des findViewById répétés). */
    private static final class ViewHolder {
        final View root;
        final CheckBox checkDone;
        final ImageView imageCategory;
        final TextView textName;
        final TextView textTarget;
        final TextView textDetails;
        final TextView textStreak;
        final ImageButton buttonMore;

        ViewHolder(View view) {
            root = view.findViewById(R.id.layout_item);
            checkDone = view.findViewById(R.id.check_done);
            imageCategory = view.findViewById(R.id.image_category);
            textName = view.findViewById(R.id.text_name);
            textTarget = view.findViewById(R.id.text_target);
            textDetails = view.findViewById(R.id.text_details);
            textStreak = view.findViewById(R.id.text_streak);
            buttonMore = view.findViewById(R.id.button_more);
        }
    }
}
