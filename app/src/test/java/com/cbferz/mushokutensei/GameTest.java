package com.cbferz.mushokutensei;

import org.junit.Test;
public class GameTest {
    @Test public void traversalAndJump(){Checks.map();}
    @Test public void combatAndProps(){Checks.fight();}
    @Test public void craftingAndTrading(){Checks.economy();}
    @Test public void persistence(){Checks.progress();}
    @Test public void multiTouch(){Checks.touch();}
    @Test public void grimoire(){Checks.spells();}
    @Test public void meleeAndCompanions(){Checks.swordAndParty();}
    @Test public void bookInterface(){Checks.bookTouch();}
    @Test public void meshBudgets(){Checks.geometry();}
}
