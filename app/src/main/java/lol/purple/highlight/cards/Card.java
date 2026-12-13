package lol.purple.highlight.cards;

import android.content.Context;
import android.view.View;

/** Карточка островка. compact — строка в пилюле, expanded — панель. */
public interface Card {
    String id();
    String title();
    String compact(Context c);
    View expanded(Context c);
    default void tick() {}
}
