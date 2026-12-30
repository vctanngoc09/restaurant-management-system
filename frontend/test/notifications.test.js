import test from "node:test";
import assert from "node:assert/strict";
import { changesInbox, destination, mergePage } from "../src/features/notifications/notificationRules.js";
import { REALTIME_EVENTS as E } from "../src/constants/realtime.js";
import { ROLES } from "../src/constants/roles.js";

test("only relevant state transitions trigger a notification reload", () => {
  for (const [type, status] of [
    [E.ORDER_ITEM_STATUS_CHANGED, "READY"],
    [E.ORDER_STATUS_CHANGED, "CANCELLED"],
    [E.PRODUCT_AVAILABILITY_CHANGED, "OUT_OF_STOCK"],
  ]) {
    assert.equal(changesInbox({ type, data: { status } }), true);
    assert.equal(changesInbox({ type, data: { status: "PROCESSING" } }), false);
  }
  assert.equal(changesInbox({ type: E.SERVICE_REQUEST_RESOLVED }), true);
  assert.equal(changesInbox({ type: E.TABLE_STATUS_CHANGED }), false);
});

test("links target role-appropriate screens and carry the relevant order or table", () => {
  const request = { type: E.SERVICE_REQUEST_CREATED, requestId: 7, tableId: 42 };
  assert.equal(destination(request, [ROLES.ADMIN], "/admin").path, "/admin/tables");
  assert.deepEqual(destination(request, [ROLES.WAITER], "/waiter"),
    { path: "/waiter", state: { openWaiterTableId: 42 } });
  const payment = { type: E.PAYMENT_REQUESTED, orderId: 32 };
  assert.equal(destination(payment, [ROLES.ADMIN], "/admin").state.notificationOrderId, 32);
  assert.equal(destination(payment, [ROLES.CASHIER], "/cashier").state.notificationOrderId, 32);
  assert.equal(destination({ type: E.KITCHEN_TICKET_CREATED }, [ROLES.CHEF], "/chef").path, "/chef");
});

test("pages stay ordered without duplicates or gaps after reconnect", () => {
  const page = (ids, hasMore = true) => ({ items: ids.map(id => ({ id })), hasMore });
  const a = mergePage(page([4, 3]), page([3, 2, 1], false), true);
  assert.deepEqual(a, page([4, 3, 2, 1], false));
  assert.deepEqual(mergePage(a, page([5, 4])), page([5, 4, 3, 2]));
  assert.deepEqual(mergePage(page([4, 3], false), page([5, 4])), page([5, 4]));
  assert.deepEqual(mergePage(a, page([9, 8])), page([9, 8]));
});
