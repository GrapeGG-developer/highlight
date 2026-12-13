package lol.purple.highlight.cards;

import android.content.Context;
import android.view.View;

/** Карточка островка. compact — текст в пилюле, expanded — панель. */
public interface Card {
    String id();
    String title();
    String compact(Context c);
    View expanded(Context c);
    int iconRes();
    String accent();   // цвет акцента "#RRGGBB"
    default void tick() {}
}
