package projectplanner.service;


import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class TimeCalculationService {


    private final ProjectService projectService;

    public TimeCalculationService(ProjectService projectService) {
        this.projectService = projectService;
    }



    public BigDecimal calcTotalHours() {
        return BigDecimal.ZERO;
    }

    public double calcDailyHours() {
        return 0.0;
    }

}


    /*s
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