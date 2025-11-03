package framework.application.core;

import framework.application.players.UCIPlayer;

public class Program {
    public static void main(String[] args) {
        if(args.length > 0) {
            switch (args[0]) {
                case "uci": {
                    if(args.length > 1) {
                        String botName = args[1];
                        try {
                            UCIPlayer.CreatePlayer(botName);
                        } catch (Exception e) {
                            System.err.println(e);
                        }
                    }
                    break;
                }
            }
        } else {
            ChallengeController cc = new ChallengeController();
        }
    }
}
