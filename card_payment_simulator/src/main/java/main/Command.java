package main;

import java.util.List;

public class Command {
    public static class FraudCommand {
        public String type;
        public int userId;
        public int cardId;
    }

    public String type;
    public List<FraudCommand> fraudCommands;

    public boolean isShutdown() {
        return type.equals("shutdown");
    }

    public void appendFraudPayments(Payment.Executor executor, FraudGenerator fraudGenerator) {
        if (isShutdown()) { return; }

        for (FraudCommand fraudCommand : fraudCommands) {
            switch (fraudCommand.type) {
                case "localMassWithdraws":
                    executor.addPayments(fraudGenerator.localMassWithdraws(fraudCommand.userId, fraudCommand.cardId));
                    break;
                case "globalMassWithdraws":
                    executor.addPayments(fraudGenerator.globalMassWithdraws(fraudCommand.userId, fraudCommand.cardId));
                    break;
                case "localBigWithdraw":
                    executor.addPayments(fraudGenerator.localBigWithdraw(fraudCommand.userId, fraudCommand.cardId));
                    break;
                case "globalBigWithdraw":
                    executor.addPayments(fraudGenerator.globalBigWithdraw(fraudCommand.userId, fraudCommand.cardId));
                    break;
            }
        }
    }
}
