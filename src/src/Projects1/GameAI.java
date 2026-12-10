package Projects1;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.ThreadLocalRandom;

public class GameAI {

    /**
     Adds 1 or 2 random monsters to the given encounter queue.
     The queue now belongs to a room, not to the whole game.
     */
    public void addRandom(Queue<Monster> encounters) {
        addRandom(encounters, ThreadLocalRandom.current().nextInt(1, 3));
    }

    public void addRandom(Queue<Monster> encounters, int count) {
        for (int i = 0; i < count; i++) {
            int randomNumber = ThreadLocalRandom.current().nextInt(1, 4);

            if (randomNumber == 1) {
                encounters.add(new Skeleton());
            } else if (randomNumber == 2) {
                encounters.add(new Goblin());
            } else {
                encounters.add(new Orc());
            }
        }
    }

    /**
     Fights the first monster in the room queue.
     The winner takes the monster's currency and item.
     */
    public boolean fightBattle(Queue<Monster> encounters,
                               ArrayList<Integer> playerCurrency,
                               LinkedList<String> playerItems) {

        if (encounters.isEmpty()) {
            System.out.println("There are no enemies nearby");
            return false;
        }

        Monster monster = encounters.poll();
        ArrayList<Integer> monsterCurrency = monster.getCurrency();

        for (int i = 0; i < 3; i++) {
            playerCurrency.set(i, playerCurrency.get(i) + monsterCurrency.get(i));
        }

        if (!monster.getItem().equals("None")) {
            playerItems.add(monster.getItem());
        }
        return true;
    }

    public void display(Queue<Monster> encounters) {
        for (Monster monster : encounters) {
            System.out.print(monster.getName() + " ");
        }
        System.out.println();
    }
}
