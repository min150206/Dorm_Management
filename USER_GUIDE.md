# Dormitory Management User Guide

Use this guide after the **Login** window opens. For installation, database setup and the first administrator login, see the [README](README.md).

| I am a… | Start here |
| --- | --- |
| Administrator | [Set up a resident, assign rooms and handle billing](#administrator) |
| Student | [View my room, submit a request or report a payment](#student) |
| Maintenance staff member | [Find and close a repair request](#maintenance-staff) |

Sign in with your dorm username and password and select **Login**. Students use their student ID as the username. Your role determines which screens open. Select **Refresh Data** to reload the current screen after another user makes a change. Select **Logout** before switching accounts.

## Administrator

### Set up the first resident

The following example uses seeded student `10422001` and a new two-bed room, A–101. On an existing database, choose an unused room number in the building and a student who needs a room.

1. **Create the room.** Open **Rooms & Residents**. Enter building `A` and room number `101`, choose **2-Bed Standard** and **MALE**, then select **+ Add Room**. Look for the room in the list. It starts **AVAILABLE** with occupancy **0 / 2**.
2. **Issue the login.** Open **Unassigned Students** in the sidebar. The page title is **Students & Dorm Accounts**. Choose **No Account** and select student `10422001`. The **Issue Dorm Account** form fills with the existing profile. Enter a password of 6–128 characters without whitespace and select **+ Create Student Account**. Give the student their ID and the password you set.
3. **Assign the bed.** Switch the filter to **Unassigned Only** and select the student again. Choose A–101, select a future contract end date and click **Assign**. This form starts the contract today. To enter both start and end dates, use **+ Assign to Room** on the room detail screen instead.
4. **Verify the assignment.** Under **Rooms & Residents**, double-click A–101 or select it and click **View Selected Room Detail**. Confirm the resident appears with contract dates and the occupancy is **1 / 2**. The student can now sign in and see the room under **Home (My Room)**.

**Adding a student who has no profile yet?** In **Issue Dorm Account**, enter their numeric student ID (up to 10 digits), full name, unique email, phone number (10 digits starting with 0), gender and password. Select **+ Create Student Account**. For a profile already on file, select the existing record to link the login.

### Manage a room or account

| Task | Steps and expected result |
| --- | --- |
| Find a resident | Open **Unassigned Students**, choose **All Students**, and search by ID or name. The table includes residents who already have a room. |
| Move a resident | Open their current room detail, select the resident, choose an available destination and click **Move Selected**. The old contract closes, the new contract starts today and both rooms’ occupancy figures update. |
| Check a resident out | In room detail, verify the resident and select **Check Out Selected**. This ends the active contract and releases the bed. Use **Refresh Data** to verify the resident list. |
| Put a room under maintenance | In room detail, choose **MAINTENANCE** and click **Update Status**. This blocks new assignments. When the room is ready, choose **AVAILABLE** and click **Update Status** again. The app calculates availability from occupancy and capacity. |
| Lock or unlock a student login | Select the student under **Unassigned Students** and click **Lock / Unlock**. Check the account status in the row. Locking prevents subsequent logins. The room assignment is managed separately. |

### Issue an invoice and handle a payment report

1. Open **Payments & Invoices** and select the resident’s active contract. Check the student ID and room before entering a charge.
2. Enter a title such as `December room fee` and a whole VND amount such as `1000000`. Enter digits without separators or a currency symbol, then select **+ Create Invoice**. The invoice starts as **UNPAID**.
3. When the student reports a payment, use the **Pending Confirmation** filter to find the invoice. Check the payment against your records. Select the row and click **Confirm Paid** to mark it **PAID** and record the confirmation time. Choose **Reject Report** if the report cannot be confirmed. The invoice returns to **UNPAID**.
4. If you have already verified a payment directly, **Confirm Paid** can also settle an **UNPAID** invoice. Choose **Paid Only** to check the completed record.

### Handle a student request

Open **Room Issues**, select the request and read its description. Use **Set Processing** when work starts, **Mark Resolved** when it is complete, or **Reject** to decline it. Resolved and rejected requests are final. For an approved **ROOM_CHANGE** or **CHECK_OUT**, also perform the move or checkout in the resident’s current room detail. Closing the request updates its status. The room-detail action updates the resident’s contract and occupancy.

## Student

### View your room

Open **Home (My Room)** to see your profile, building and room number, room type, occupancy, and the residents sharing your room. If you see **NO ROOM ASSIGNED**, your login is active and an admin still needs to assign you a room.

### Submit or track a request

1. Open **Room Issues**. Check the displayed room, then choose **REPAIR**, **ROOM_CHANGE** or **CHECK_OUT**.
2. Enter a short title and a description that tells staff what you need. For example, use **Ceiling fan stops after five minutes** and identify which fan is affected.
3. Select **Submit Request**. Your new entry appears in **Your Requests History** as **PENDING**. Use the status filter and **Refresh Data** to track it. **PROCESSING** means work has started. **RESOLVED** or **REJECTED** means the request is closed.

### Report a payment

Open **Payments**, select your **UNPAID** invoice and check the title and amount. After making the payment through your dorm’s payment arrangements, click **Report Paid**. The app records your report for admin review. While it is pending, the row stays in the upper table and its amount is excluded from **Total Due**. After confirmation, it moves to the paid history with a timestamp. If the admin rejects the report, the invoice returns to **UNPAID**.

## Maintenance staff

1. Sign in with your staff account. **Repair Requests** opens and shows **REPAIR** tickets.
2. Select a request and read its description. You can select a room to narrow the list or click **Clear Room Filter** to see repairs across rooms.
3. Select **Set Processing** when you begin work. After verifying the repair, select the same request and choose **Mark Resolved**. Check the row before closing it because the final status cannot be reopened through this screen. If a repair request should be declined, ask an administrator to review it. The **Reject** action is available on the administrator’s screen.

## Common questions

| What you see | What to do |
| --- | --- |
| A student ID exists but login fails | Ask an admin to check whether the profile has a dorm account and whether the account is locked. Use the password issued for that student ID. |
| A room is missing or an assignment fails | Check the building and status filters, remaining beds, maintenance status and gender match. A student who already has an active contract must use **Move Selected**. |
| **Submit Request** is disabled or submission fails | Ask an admin to verify your room assignment and the contract end date. Submission requires a current contract for that room, a title and a description. |
| An invoice is still visible after **Report Paid** | Look at its status. **PENDING_CONFIRMATION** means the admin still needs to review the report. Select **Refresh Data** after the review. |
