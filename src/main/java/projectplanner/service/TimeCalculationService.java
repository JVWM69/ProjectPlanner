package projectplanner.service;

public class TimeCalculationService {

    /*
    ROUGH:
• Angiv estimerede timer
    - Hvor mange timer hver task skal have
• Beregn samlet tidsforbrug
    - Læg alle
• Beregn dagligt timebehov for at overholde deadlines
    - fordel estimeret tidsforbrug over dage
    */

    /*
    Brug stream til udregning
    9t / (3p * dage)
     */

    private double workHoursPerDay;

    public TimeCalculationService(double workHoursPerDay) {
        this.workHoursPerDay = workHoursPerDay;
    }



    public double calcTotalHours() {

    }

    public double calcDailyHours() {

    }

}
