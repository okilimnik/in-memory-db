(ns hometask.api
  (:require
   [hometask.handler :as handler]
   [muuntaja.core :as m]
   [reitit.ring :as ring]
   [reitit.ring.coercion :as rrc]
   [reitit.ring.middleware.exception :as exception]
   [reitit.ring.middleware.muuntaja :as muuntaja]
   [reitit.ring.middleware.parameters :as parameters]))

(def middleware-db
  {:name ::db
   :compile (fn [{:keys [db]} _]
              (fn [handler]
                (fn [req]
                  (handler (assoc req :db db)))))})

(defn router [db]
  (ring/ring-handler
   (ring/router
    [["/items" {:post {:handler handler/insert!}}]
     ["/items/bulk" {:post {:handler handler/insert-bulk!}}]
     ["/items/query" {:post {:handler handler/query}}]
     ["/item/:id" {:get {:parameters {:path {:id int?}}
                         :handler handler/get-by-id}
                   :put {:parameters {:path {:id int?}}
                         :handler handler/update!}
                   :delete {:parameters {:path {:id int?}}
                            :handler handler/delete!}}]]
    {:data {:db db
            :muuntaja   m/instance
            :middleware [parameters/parameters-middleware ; decoding query & form params
                         muuntaja/format-middleware       ; content negotiation
                         exception/exception-middleware   ; converting exceptions to HTTP responses
                         rrc/coerce-request-middleware
                         rrc/coerce-response-middleware
                         middleware-db]}})))