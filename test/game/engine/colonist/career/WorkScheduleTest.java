package game.engine.colonist.career;

import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.Barista;
import game.engine.colonist.career.profession.Engineer;
import game.engine.colonist.career.profession.Profession;
import game.engine.time.GameTime;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorkScheduleTest {

    private static GameTime at(int weekday, int hour) {
        return new GameTime(0, hour, weekday, weekday, 0);
    }

    @Test
    void baristaWorksTwoToTenEveryDay() {
        WorkSchedule s = new Barista().defaultSchedule();
        for (int d = 0; d < 7; d++) {
            assertFalse(s.isWorkTime(at(d, 13)));
            assertTrue(s.isWorkTime(at(d, 14)));
            assertTrue(s.isWorkTime(at(d, 21)));
            assertFalse(s.isWorkTime(at(d, 22)));
        }
    }

    @Test
    void defaultProfessionIsOffAtTheWeekend() {
        WorkSchedule s = new Engineer().defaultSchedule();
        assertTrue(s.isWorkTime(at(1, 17)));
        assertFalse(s.isWorkTime(at(1, 18)));
        assertFalse(s.isWorkTime(at(0, 10)));
        assertFalse(s.isWorkTime(at(6, 10)));
    }

    @Test
    void singleHoursCanBeToggled() {
        WorkSchedule s = new Engineer().defaultSchedule();
        s.setHour(2, 12, false); // a lunch break on weekday 2
        assertTrue(s.isWorkTime(at(2, 11)));
        assertFalse(s.isWorkTime(at(2, 12)));
        assertTrue(s.isWorkTime(at(2, 13)));
        assertTrue(s.isWorkTime(at(3, 12)), "other days untouched");

        s.setHour(0, 3, true); // a night shift hour on a day off
        assertTrue(s.isWorking(0, 3));
        assertFalse(s.isWorking(0, 4));
    }

    @Test
    void eachColonistHasTheirOwnTimetable() {
        Profession barista = new Barista();
        Colonist a = new Colonist(null, "A", 'F');
        Colonist b = new Colonist(null, "B", 'M');
        a.setProfession(barista);
        b.setProfession(barista);

        a.getSchedule().clear(3);
        assertFalse(a.getSchedule().isWorkTime(at(3, 15)));
        assertTrue(b.getSchedule().isWorkTime(at(3, 15)), "changing one colonist's hours leaves the other alone");

        a.setProfession(barista);
        assertTrue(a.getSchedule().isWorkTime(at(3, 15)), "a new profession resets to its default");
    }
}
