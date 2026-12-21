package com.chechotkin.webHookDeliveryScheduler;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;


public class Scheduler {
    enum Outcome{
        TIMEOUT,
        SUCCESS,
        FAILED;
        boolean isFailure(){
            return this != SUCCESS;
        }
    }
    static class Attempt{
        private String event_id;
        private String endpoint_id;
        private int attempt_no;
        private  Outcome outcome;
        private LocalDateTime at;


        public Attempt(String event_id, String endpoint_id, int attempt_no, Outcome outcome, LocalDateTime at) {
            this.event_id = event_id;
            this.endpoint_id = endpoint_id;
            this.attempt_no = attempt_no;
            this.outcome = outcome;
            this.at = at;
        }
    }
    static class Event {
        private String event_id;
        private String merchant_id;
        private LocalDateTime created_at;
        private Attempt attempt;

        public Event(String event_id, String merchant_id, LocalDateTime created_at) {
            this.event_id = event_id;
            this.merchant_id = merchant_id;
            this.created_at = created_at;
        }
    }
    static class Endpoint{
        private String endpoint_id;
        private String merchant_id;
        private int max_retries;

        public Endpoint(String endpoint_id,String merchant_id, int max_retries) {
            this.max_retries = max_retries;
            this.merchant_id = merchant_id;
            this.endpoint_id = endpoint_id;
        }

    }
    static class Merchant{
        String merchantId;



        Map<String, Event> events = new HashMap<>();



        public Merchant(String merchantId) {
            this.merchantId = merchantId;
        }
    }
    Map<String, Endpoint> endpoints = new HashMap<>();

    Map<String, Merchant> merchantsMap = new HashMap<>();

    public void Scheduler(List<Event> events){
        setUpEndpoints();
        List<Merchant> merchants = endpoints.values().stream()
                .map(c -> new Merchant(c.merchant_id)).toList();
        merchants.stream()
                .map( c -> merchantsMap.put(c.merchantId, c));

        for(Event e : events){
            if(merchants.contains(e.merchant_id)){
                merchantsMap.get(e.merchant_id).events.put(e.event_id, e);
            }
        }

    }

    private void setUpEndpoints() {
        endpoints.put("e1", new Endpoint("e1", "m1", 3));
        endpoints.put("e2", new Endpoint("e2", "m2", 4));
    }

    LocalDateTime lastAttemptTime = null;
    final LocalDateTime NOW = LocalDateTime.now();

    public void makeAttempt(Attempt currAttempt){
        Endpoint endpoint = endpoints.get(currAttempt.endpoint_id);

        Event event = merchantsMap.get(endpoint.merchant_id).events.values().stream()
                .filter(e -> e.equals(currAttempt.event_id))
                .findFirst()
                .orElse(null);
        Attempt attempt = event.attempt;
        if(event.attempt == null) {
            event.attempt = new Attempt(event.event_id, endpoint.endpoint_id, 0, currAttempt.outcome, currAttempt.at);
            lastAttemptTime = currAttempt.at;
        }
        else if(event != null && attempt.outcome != Outcome.TIMEOUT ){
            if(NOW.isAfter(nextAttemptTime(event.attempt.attempt_no))){
                event.attempt.attempt_no++;
                attempt.outcome = attempt.attempt_no > endpoint.max_retries ? Outcome.TIMEOUT : currAttempt.outcome;
                attempt.at = LocalDateTime.now();
                lastAttemptTime = attempt.at;

            }
        }
    }



    private LocalDateTime nextAttemptTime(int attemptsMade){
        return lastAttemptTime.plusMinutes((long) Math.pow(2, attemptsMade));
    }


}
