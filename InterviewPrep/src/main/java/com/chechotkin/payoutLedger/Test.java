package com.chechotkin.payoutLedger;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static com.chechotkin.payoutLedger.Ledger.*;

public class Test {
    static final List<Event> EVENTS;

    static {
        EVENTS = List.of(
                Event.charge("t1", "m1", 50_000L, LocalDateTime.parse("2026-01-01T09:00:00")),
                Event.charge("t2", "m1", 12_000L, LocalDateTime.parse("2026-01-01T14:30:00")),
                Event.charge("t3", "m2", 8_000L, LocalDateTime.parse("2026-01-01T16:00:00")),
                Event.refund("t2", 4_000L, LocalDateTime.parse("2026-01-02T10:00:00")),
                Event.charge("t4", "m1", 25_000L, LocalDateTime.parse("2026-01-02T11:00:00")),
                Event.dispute("t1", LocalDateTime.parse("2026-01-02T13:00:00")),
                Event.charge("t5", "m2", 3_000L, LocalDateTime.parse("2026-01-03T08:00:00")),
                Event.refund("t2", 4_000L, LocalDateTime.parse("2026-01-03T09:00:00")),
                Event.refund("t3", 8_000L, LocalDateTime.parse("2026-01-03T10:00:00")),
                Event.dispute("t3", LocalDateTime.parse("2026-01-03T11:00:00")),
                Event.resolve("t1", LocalDateTime.parse("2026-01-04T12:00:00"), Outcome.WON),
                Event.dispute("t4", LocalDateTime.parse("2026-01-04T15:00:00")),
                Event.refund("t9", 1_000L, LocalDateTime.parse("2026-01-04T16:00:00")),
                Event.refund("t2", 9_000L, LocalDateTime.parse("2026-01-05T09:00:00")),
                Event.resolve("t4", LocalDateTime.parse("2026-01-06T10:00:00"), Outcome.LOST)
        );
    }
    public static void main(String[] args){
        Ledger ledger = new Ledger();
        Map<String, Merchant> result = ledger.ledger(EVENTS);
        result.values().stream()
                .forEach(m -> System.out.println(m.toString()));
    }
}
