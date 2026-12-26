package com.eduar2tc.calculator.utils;

import com.eduar2tc.calculator.models.Calculation;
import com.eduar2tc.calculator.models.HistoryUiItem;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class HistoryUtils {
    private static final String KEY_PATTERN = "yyyy-MM-dd";

    private HistoryUtils() {}

    public static List<HistoryUiItem> flattenFromCalculations(
            List<Calculation> items,
            Locale locale,
            String todayLabel,
            String yesterdayLabel
    ) {
        List<HistoryUiItem> uiItems = new ArrayList<>();
        if (items == null || items.isEmpty()) return uiItems;

        SimpleDateFormat keyFormatter = new SimpleDateFormat(KEY_PATTERN, Locale.US);
        Map<String, List<Calculation>> map = new HashMap<>();
        Map<String, Date> keyToDate = new HashMap<>();

        for (Calculation c : items) {
            Date d = new Date(c.getTimestamp());
            String key = keyFormatter.format(d);
            map.computeIfAbsent(key, k -> new ArrayList<>()).add(c);
            keyToDate.putIfAbsent(key, d);
        }

        List<String> keys = new ArrayList<>(map.keySet());
        keys.sort((a, b) -> Long.compare(keyToDate.get(b).getTime(), keyToDate.get(a).getTime()));

        Locale displayLocale = locale != null ? locale : Locale.getDefault();
        SimpleDateFormat headerFormat = new SimpleDateFormat("d MMM yyyy", displayLocale);

        Calendar cal = Calendar.getInstance();
        String todayKey = keyFormatter.format(cal.getTime());
        cal.add(Calendar.DAY_OF_MONTH, -1);
        String yesterdayKey = keyFormatter.format(cal.getTime());

        for (String key : keys) {
            Date date = keyToDate.get(key);
            String header;
            if (key.equals(todayKey)) {
                header = todayLabel;
            } else if (key.equals(yesterdayKey)) {
                header = yesterdayLabel;
            } else {
                header = headerFormat.format(date);
            }

            uiItems.add(HistoryUiItem.createHeader(header));
            List<Calculation> list = map.get(key);
            if (list == null) continue;
            Collections.sort(list, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
            for (Calculation c : list) {
                uiItems.add(HistoryUiItem.createRow(c));
            }
        }

        return uiItems;
    }

    public static boolean isHistoryEmpty(List<Calculation> items) {
        return items == null || items.isEmpty();
    }
}
