package lazylegs.evaluation;

import java.util.Scanner;

/*
Takes input from the user to select which json file should be evaluated 
*/
public class ScenarioSelection {

    public static String selectScenario() {

        try (Scanner scanner = new Scanner(System.in)) {

            System.out.println( "Select the scenario file you would like to run:"
            );
            String filename = scanner.nextLine();
            return filename;
        }

    }

}
