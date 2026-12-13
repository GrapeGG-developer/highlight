package lol.purple.highlight.cards;

import java.util.ArrayList;
import java.util.List;

/** Реестр карточек островка. */
public class CardRegistry {
    private final List<Card> all = new ArrayList<>();

    public CardRegistry() {
        all.add(new ClockCard());
        all.add(new BatteryCard());
        all.add(new UpdateCard());
    }

    public List<Card> all() { return all; }
}
