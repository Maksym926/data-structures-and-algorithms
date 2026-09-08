package com.chechotkin.payoutLedger;

import java.time.LocalDateTime;
import java.util.*;


class Ledger {
    public enum EventType{
        CHARGE,
        REFUND,
        DISPUTE,
        RESOLVE
    }
    public enum Outcome{
        WON,
        LOST
    }
    public enum DisputedState{
        NONE,
        OPEN,
        LOST,
        WON


    }
    record Event(
            EventType eventType,
            String txn_id,
            String merchant_id,
            Long amount_cents,
            LocalDateTime timestamp,
            Outcome outcome
    ){
        public static Event charge( String txn_id, String merchant_id, Long amount_cents, LocalDateTime timestamp){
            return new Event(EventType.CHARGE, txn_id, merchant_id, amount_cents,timestamp, null);
        }
        public static Event refund(String txn_id, Long amount_cents, LocalDateTime timestamp){
            return new Event(EventType.REFUND, txn_id, null, amount_cents,timestamp, null);
        }
        public static Event dispute(String txn_id, LocalDateTime timestamp){
            return new Event(EventType.DISPUTE, txn_id, null, null, timestamp, null);
        }
        public static Event resolve(String txn_id, LocalDateTime timestamp, Outcome outcome){
            return new Event(EventType.RESOLVE, txn_id, null, null, timestamp, outcome);
        }
    }
    static class Charge{
        String txn_id;
        String merchant_id;
        long amount_cents;
        LocalDateTime timestamp;
        long refunded_cents;
        DisputedState disputedState;
        boolean isPaidOut;



        public Charge(String txn_id, String merchant_id, Long amount_cents, LocalDateTime timestamp, Long refunded_cents, DisputedState disputedState) {
            this.txn_id = txn_id;
            this.merchant_id = merchant_id;
            this.amount_cents = amount_cents;
            this.timestamp = timestamp;
            this.refunded_cents = refunded_cents;
            this.disputedState = disputedState;
            isPaidOut = false;
        }

        Boolean isFullyRefunded() { return refunded_cents == amount_cents; }
        long netAmount() { return amount_cents - refunded_cents; }
        long applyRefund(long cents){

            if(refunded_cents+cents<=amount_cents){
                refunded_cents = refunded_cents + cents;
            }

            return refunded_cents;
        }
        boolean isPayable(LocalDateTime cutOff){
            return !isPaidOut
                    && disputedState!=DisputedState.LOST
                    && disputedState!=DisputedState.OPEN
                    && timestamp.isBefore(cutOff);
        }



        @Override
        public String toString() {
            return "Charge{" +
                    "txn_id='" + txn_id + '\'' +
                    ", merchant_id='" + merchant_id + '\'' +
                    ", amount_cents=" + amount_cents +
                    ", timestamp=" + timestamp +
                    ", refunded_cents=" + refunded_cents +
                    ", disputedState=" + disputedState +
                    ", isPaidOut=" + isPaidOut +
                    '}';
        }
    }

    static class Merchant{


        private String id;
        private long onLostFees;
        private Map<String, Charge> charges = new HashMap<>();


        public Merchant(String id) {
            this.id = id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public Map<String, Charge> getCharges() {

            return charges;
        }

        public void putCharge(String txn_id, Charge charge) {
            this.charges.put(txn_id, charge);
        }

        public Long getOnLostFees() {
            return onLostFees;
        }

        public void setOnLostFees(Long onLostFees) {
            this.onLostFees = onLostFees;
        }

        public String getId() {
            return id;
        }

        public long calculateTotal(){
            long total = charges.values().stream()
                    .filter(c -> c.disputedState != DisputedState.LOST && !c.isPaidOut)
                    .mapToLong(c -> c.netAmount())
                    .sum();
            return total - onLostFees;
        }
        double disputeRateByVolume() {
            long totalVolume = charges.values().stream().mapToLong(c -> c.amount_cents).sum();
            if (totalVolume == 0) return 0;
            long disputedVolume = charges.values().stream()
                    .filter(c -> c.disputedState != DisputedState.NONE)
                    .mapToLong(c -> c.amount_cents)
                    .sum();
            return (double) disputedVolume / totalVolume;
        }
        public boolean isPaused(){
            return disputeRateByVolume() > threshold;
        }
        public long calculateAvailable(){
            long available = charges.values().stream()
                    .filter(c -> c.disputedState != DisputedState.LOST && c.disputedState != DisputedState.OPEN && !c.isPaidOut )
                    .mapToLong(c -> c.netAmount())
                    .sum();
            return available - onLostFees;
        }
        @Override
        public String toString(){
            StringBuilder sb = new StringBuilder();
            sb.append("merchant id: " + this.id + "\n");
            sb.append("merchant onLossFees" + this.onLostFees + "\n");
            charges.values().stream()
                    .forEach(charge -> sb.append(charge.toString()));
            return sb.toString();
        }


    }

    record PayoutSchedule(
            String merchant_id,
            LocalDateTime payoutTime,
            long amount
    ){
        public static PayoutSchedule issuePayout(String merchant_id, LocalDateTime payoutTime, long amount){
            return new PayoutSchedule(merchant_id, payoutTime, amount);
        }
    }
    Map<String, Charge>   chargesByTxn = new HashMap<>();
    Map<String, Merchant> merchants = new HashMap<>();
    private static final int HOLD_DAYS = 2;
    private static double threshold = 0.01;
    public  Map<String, Merchant> ledger(List<Event> events){
        for(Event e : events ){
            Charge charge = null;
            if(chargesByTxn.containsKey(e.txn_id)){
                charge = chargesByTxn.get(e.txn_id);
            }
            switch (e.eventType){
                case EventType.CHARGE:
                    if(charge==null){
                        Merchant m = merchants.computeIfAbsent(e.merchant_id(), Merchant::new);
                        Charge c = new Charge(e.txn_id(), e.merchant_id(), e.amount_cents(), e.timestamp(), 0L, DisputedState.NONE);
                        chargesByTxn.put(c.txn_id, c);
                        m.putCharge(c.txn_id, c);
                    }
                    break;
                case EventType.REFUND:
                    if(charge != null && charge.disputedState == DisputedState.NONE){
                        charge.applyRefund(e.amount_cents());
                    }
                    break;
                case EventType.DISPUTE:
                    if(charge!=null && !charge.isFullyRefunded() && charge.disputedState == DisputedState.NONE){
                        charge.disputedState = DisputedState.OPEN;
                    }
                    break;
                case EventType.RESOLVE:
                    if(charge!=null && charge.disputedState == DisputedState.OPEN){
                        charge.disputedState = (e.outcome() == Outcome.WON) ? DisputedState.WON : DisputedState.LOST;
                        if (e.outcome() == Outcome.LOST){
                            Merchant m = merchants.get(charge.merchant_id);
                            m.setOnLostFees(m.getOnLostFees() + 1500L);
                        }
                    }
                    break;

            }
        }
        return merchants;
    }
    public List<PayoutSchedule> makePayOut(LocalDateTime payoutTime){
        List<PayoutSchedule> schedules = new ArrayList<>();
        LocalDateTime cutOff = payoutTime.minusDays(HOLD_DAYS);
        for(Merchant merchant: merchants.values()){
            List<Charge> due = merchant.charges.values().stream()
                    .filter(c -> c.isPayable(cutOff)).toList();
            long amount = due.stream().mapToLong(Charge::netAmount).sum();
            if(amount > 0){
                due.stream().forEach(c-> c.isPaidOut = true);
            }
            PayoutSchedule schedule = PayoutSchedule.issuePayout(merchant.id, LocalDateTime.now(), amount);
            schedules.add(schedule);
        }
        return  schedules;

    }

}
