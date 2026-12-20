# MONS Pharmacy POS

A separate Bangladesh pharmacy POS application based on the feature workflow of Wahed Pharmacy POS.

## Isolation and safety
- This application lives in its own `/mons-pharmacy/` path.
- It must use a dedicated Supabase project, URL, publishable key, database schema, and Auth users.
- Never reuse Wahed Pharmacy's Supabase project, keys, owner user ID, cache keys, or authentication sessions.
- Wahed Pharmacy files and production data must remain unchanged.

## Functional parity target
- Dashboard; products and medicine batches
- Purchases and purchase history
- Sales, discounts (percentage and fixed amount), sales history, receipts
- Barcode/QR scanning and manual product entry
- Box/strip/piece unit conversion
- Stock, low-stock alerts, batch and expiry tracking
- Customers, suppliers, customer dues and supplier payments
- Expenses and profit/loss
- Daily, monthly and custom-date reports; PDF/Excel export
- Backup, restore and cloud sync
- Owner and seller roles; sellers can perform normal operations but cannot delete
- Light/dark themes; responsive phone and laptop layouts
- BDT currency and Bangladesh phone-number conventions
- No preloaded medicine catalogue; no homeopathic or veterinary catalogue

## Build sequence
1. Establish the separate app shell and isolated backend.
2. Port and validate core POS workflows without changing Wahed.
3. Implement reports, backup/restore, permissions and responsive UI.
4. Test on Android Chrome and desktop Chrome before publishing.

## Backend setup required
Create a new Supabase project exclusively for MONS Pharmacy POS. Configure its URL and publishable key in the MONS app only, then apply a dedicated schema and row-level security policies. Do not paste Wahed credentials into this project.
