package org.flexstudios.expenses;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class UpdateCheckerTest {

    @Test
    public void buildsReleaseAssetUrl() {
        assertEquals("https://github.com/Shashwat-Gupta57/Expenses/releases/download/v1.7.0/Expenses.apk",
                UpdateChecker.apkUrl("1.7.0"));
        assertEquals("https://github.com/Shashwat-Gupta57/Expenses/releases/download/v2.0.0-beta1/Expenses.apk",
                UpdateChecker.apkUrl("2.0.0-beta1"));
    }

    @Test
    public void rejectsNamesThatCouldLeaveTheReleasePath() {
        assertNull(UpdateChecker.apkUrl(null));
        assertNull(UpdateChecker.apkUrl(""));
        assertNull(UpdateChecker.apkUrl("../../evil"));
        assertNull(UpdateChecker.apkUrl("1.0/../../x"));
        assertNull(UpdateChecker.apkUrl("1.0?x=https://evil"));
        assertNull(UpdateChecker.apkUrl("1.0 0"));
    }
}
