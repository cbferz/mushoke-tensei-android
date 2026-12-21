package com.cbferz.mushokutensei;

import org.junit.Test;
public class GameTest {
    @Test public void gates(){Checks.gates();}
    @Test public void radiance() throws java.io.IOException {Checks.radiance();}
    @Test public void tempest(){Checks.tempest();}
    @Test public void campaign(){CampaignChecks.run();}
    @Test public void traversalAndJump(){Checks.map();}
    @Test public void combatAndProps(){Checks.fight();}
    @Test public void craftingAndTrading(){Checks.economy();}
    @Test public void persistence(){Checks.progress();}
    @Test public void multiTouch(){Checks.touch();}
    @Test public void grimoire(){Checks.spells();}
    @Test public void meleeAndCompanions(){Checks.swordAndParty();}
    @Test public void bookInterface(){Checks.bookTouch();}
    @Test public void freeAimAndMana(){Checks.freeCast();}
    @Test public void airTargets(){Checks.archery();}
    @Test public void walkingAndRunning() throws java.io.IOException {Checks.gait();}
    @Test public void meshBudgets(){Checks.geometry();}
    @Test public void atlas(){Checks.atlas();}
    @Test public void adventure(){Checks.adventure();}
    @Test public void maze(){Checks.maze();}
    @Test public void runes(){Checks.runes();}
    @Test public void steel(){Checks.steel();}
    @Test public void duels(){Checks.duels();}
}
