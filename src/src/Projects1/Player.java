package Projects1;


import java.util.HashMap;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class Player {

    private ArrayList<Integer> currency = new ArrayList<>(List.of(0,0,0));
    private HashMap<String, Integer> items = new HashMap<>();


    public ArrayList<Integer> getCurrency(){
        return currency;
    }

    public HashMap<String, Integer> getItems(){
        return items;
    }

    public String displayCurrency(){
        String ans = "Gold: " + currency.get(0)
         + " -- Silver: " + currency.get(1) + " -- Copper: " + currency.get(2);
        return ans;
    }

    public String displayItems() {

        if (items.isEmpty()) {
            return "You have no items";
        }

        StringBuilder sb = new StringBuilder("---------------Items--------------- \n");
        for (String item : items.keySet()) {
            sb.append(item).append(": ").append(items.get(item)).append("\n");
        }
        return sb.toString().trim();
    }

}
