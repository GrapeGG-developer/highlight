package lol.purple.highlight.cards;

import java.util.ArrayList;
import java.util.List;

/** Реестр карточек. Порядок = порядок свайпов на островке. */
public class CardRegistry {
    private final List<Card> all = new ArrayList<>();

    public CardRegistry() {
        all.add(new ClockCard());
        all.add(new BatteryCard());
        all.add(new UpdateCard());
        all.add(new GspStatusCard());
        // TODO (roadmap): CalendarCard, RecorderCard, GoogleCard, SecurityCard, XiaomiCard, MiniGameCard
    }

    public List<Card> all() { return all; }
}
