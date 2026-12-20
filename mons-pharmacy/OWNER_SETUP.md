# MONS Pharmacy POS — প্রথম Owner চালু করার নিয়ম

এই অ্যাপের প্রথম account নিরাপত্তার জন্য স্বয়ংক্রিয়ভাবে Owner হয় না। প্রথমে নির্ধারিত Owner নিজে অ্যাপে Register করে ইমেইল verify করবেন। তারপর Supabase Dashboard → SQL Editor-এ নিচের SQL চালিয়ে শুধু সেই ইমেইলকে Owner করুন।

```sql
update public.mons_profiles
set role = 'owner', owner_id = null
where lower(email) = lower('YOUR_OWNER_EMAIL');
```

`YOUR_OWNER_EMAIL`-এর জায়গায় আপনার নিজের নিবন্ধিত ইমেইল বসাবেন। এরপর অ্যাপ থেকে logout/login করলে OWNER দেখা যাবে। অন্য কাউকে Owner করবেন না। Seller আগে account তৈরি ও email verify করবে; Owner → Settings থেকে তার email যুক্ত করবেন।

## আলাদা প্রজেক্ট
- Supabase project: `duespcttsurjyuchpdxh`
- App directory: `/mons-pharmacy/`
- Wahed Pharmacy-এর database, auth, keys, cache ও local storage থেকে সম্পূর্ণ আলাদা।

## Deployment
এই directory-টি GitHub Pages-এ publish করতে repository-র default branch-এ merge করতে হবে। Pages deploy সফল হওয়ার আগে live URL কাজ করবে না.

## Email confirmation redirect

After GitHub Pages is deployed, open Supabase Dashboard → Authentication → URL Configuration and set:

- Site URL: `https://mdoyaliunnabi-afk.github.io/mons-website/mons-pharmacy/`
- Redirect URL allow-list: add the same URL.

The registration form redirects email confirmation back to the current MONS Pharmacy app URL. Keep the redirect limited to this app.
