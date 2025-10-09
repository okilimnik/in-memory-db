(ns hometask.api
  (:require
   [hometask.handler :as handler]
   [reitit.ring :as ring]
   [reitit.ring.middleware.parameters :as parameters]
   [ring.middleware.keyword-params :refer [wrap-keyword-params]]))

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
     ["/items/:id" {:get {:parameters {:path {:id int?}}}
                    :handler handler/get-by-id}]
     ["/items/:id" {:put {:parameters {:path {:id int?}}}
                    :handler handler/update!}]
     ["/items/:id" {:put {:parameters {:path {:id int?}}}
                    :handler handler/delete!}]
     ["/items/query" {:post {:parameters {:path {:id int?}}}
                      :handler handler/query}]]
    {:data {:db db
            :middleware [parameters/parameters-middleware
                         wrap-keyword-params
                         middleware-db]}})
   (ring/routes
    (ring/create-default-handler
     {:not-found (constantly {:status 404 :body "Not found"})}))))