package Projects1;

import java.util.ArrayList;
import java.util.List;

public class Boss implements Monster {

    private final String name = "Dragon";
    private final ArrayList<Integer> currency = new ArrayList<>(List.of(500, 800, 1200));
    private final String item = "Dragon Scale";

    @Override
    public String getItem() {
        return item;
    }

    @Override
    public ArrayList<Integer> getCurrency() {
        return currency;
    }

    @Override
    public String getName() {
        return name;
    }
}
