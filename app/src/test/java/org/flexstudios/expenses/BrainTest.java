package org.flexstudios.expenses;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BrainTest {

    private static Expense split(long stamp, String payer, double amount, String... people) {
        Expense e = new Expense(stamp, "x", "", payer, amount);
        for (String p : people) e.addParticipant(p, amount / people.length);
        return e;
    }

    @Test
    public void simplifySettlesEveryoneWithFewestPayments() {
        Trip t = new Trip("T", "", "a");
        t.expenses.add(split(1, "a", 300, "a", "b", "c")); // b,c owe a 100 each
        t.expenses.add(split(2, "b", 90, "a", "b", "c"));  // a,c owe b 30 each
        Brain brain = new Brain(t);

        Map<String, Double> net = brain.netBalances();
        assertEquals(170, net.get("a"), 0.001);
        assertEquals(-40, net.get("b"), 0.001);
        assertEquals(-130, net.get("c"), 0.001);

        List<Brain.Transfer> plan = Brain.simplify(net);
        assertEquals(2, plan.size());
        Map<String, Double> after = new HashMap<>(net);
        for (Brain.Transfer x : plan) {
            after.merge(x.from, x.amount, Double::sum);
            after.merge(x.to, -x.amount, Double::sum);
        }
        for (double v : after.values()) assertEquals(0, v, 0.01);
    }

    @Test
    public void simplifyEmptyWhenSettled() {
        Map<String, Double> net = new HashMap<>();
        net.put("a", 0.004);
        net.put("b", -0.004);
        assertTrue(Brain.simplify(net).isEmpty());
    }

    @Test
    public void netForMatchesPairwiseBalances() {
        Trip t = new Trip("T", "", "a");
        t.expenses.add(split(1, "a", 300, "a", "b", "c"));
        Brain brain = new Brain(t);
        brain.calculate();
        assertEquals(200, brain.netFor("a"), 0.001);
        assertEquals(-100, brain.netFor("b"), 0.001);
    }

    @Test
    public void transfersExcludedFromSpendAndDetectedForOldData() {
        Trip t = new Trip("T", "", "a");
        t.expenses.add(split(1, "a", 300, "a", "b", "c"));
        Expense legacy = new Expense(2, "b paid a", "", "b", 100); // old clients never synced description
        legacy.addParticipant("a", 100);
        t.expenses.add(legacy);
        Expense lunch = new Expense(3, "b paid for lunch", "", "b", 50);
        lunch.addParticipant("a", 50);
        t.expenses.add(lunch);

        assertTrue(legacy.isTransfer());
        assertFalse(lunch.isTransfer());
        assertEquals(350, new Brain(t).totalSpend(), 0.001);
    }

    @Test
    public void encodingRoundTripsDescriptionAndStaysCompatible() {
        Expense e = split(5, "a", 120, "a", "b");
        e.description = Expense.DESC_SETTLE;
        e.paidOn = 777;
        Expense back = EncodingManager.deserializeExpense(EncodingManager.serializeExpense(e));
        assertEquals(Expense.DESC_SETTLE, back.description);
        assertEquals(777, back.paidOn);
        assertEquals(60, back.shareOf("b"), 0.001);

        // A string written by the previous app version (7 fields, no description) still parses.
        String old = "x" + EncodingManager.FIELD_SEP + "a" + EncodingManager.FIELD_SEP + "120.0" + EncodingManager.FIELD_SEP
                + "5" + EncodingManager.FIELD_SEP + "b+120.0" + EncodingManager.FIELD_SEP + EncodingManager.FIELD_SEP + "777";
        Expense o = EncodingManager.deserializeExpense(old);
        assertEquals(777, o.paidOn);
        assertEquals("", o.description);
    }

    @Test
    public void tripMetadataSurvivesPipeInName() {
        Trip t = new Trip("Goa | Day 1", "a|b", "me");
        t.icon = "Beach";
        Trip back = new Trip("", "", "");
        EncodingManager.parseTripMetadata(back, EncodingManager.serializeTripMetadata(t));
        assertEquals("Goa / Day 1", back.Name);
        assertEquals("me", back.Creator);
        assertEquals("Beach", back.icon);
    }
}
