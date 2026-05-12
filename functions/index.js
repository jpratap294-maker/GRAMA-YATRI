const functions = require('firebase-functions');
const admin = require('firebase-admin');
admin.initializeApp();

/**
 * Trigger: When a new alert is created in Firestore.
 * Purpose: Send a push notification to all users subscribed to the route.
 * Topic: route_{routeId}
 */
exports.sendAlertNotification = functions.firestore
    .document('alerts/{alertId}')
    .onCreate(async (snapshot, context) => {
        const alertData = snapshot.data();
        const routeId = alertData.routeId;
        const alertType = alertData.alertType;
        const message = alertData.message || "New update available for your route.";

        const payload = {
            data: {
                title: `🚨 GramaYatri: ${alertType.toUpperCase()} Alert`,
                body: message,
                routeId: routeId,
                alertId: context.params.alertId,
                type: "ALERT"
            },
            topic: `route_${routeId}`
        };

        try {
            const response = await admin.messaging().send(payload);
            console.log('Successfully sent message:', response);
            return response;
        } catch (error) {
            console.error('Error sending message:', error);
            throw error;
        }
    });

/**
 * Scheduled Function (Cleanup): Auto-archive pings after 24 hours.
 * Note: Requires Firebase Blaze plan.
 */
exports.archiveStalePings = functions.pubsub.schedule('every 1 hours').onRun(async (context) => {
    const twentyFourHoursAgo = Date.now() - (24 * 60 * 60 * 1000);
    const pingsRef = admin.database().ref('pings');
    
    // This is a simplified logic. In a real app, you'd iterate routes.
    const snapshot = await pingsRef.once('value');
    const routes = snapshot.val();
    
    if (!routes) return null;

    const updates = {};
    Object.keys(routes).forEach(routeId => {
        const pings = routes[routeId];
        Object.keys(pings).forEach(pingId => {
            if (pings[pingId].server_timestamp < twentyFourHoursAgo) {
                updates[`${routeId}/${pingId}/is_archived`] = true;
            }
        });
    });

    return pingsRef.update(updates);
});
