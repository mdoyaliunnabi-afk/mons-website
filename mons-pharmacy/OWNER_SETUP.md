# MONS Pharmacy — Owner-only account setup

MONS Pharmacy-তে Seller role থাকবে না। প্রত্যেকটি নতুন অ্যাকাউন্ট নিজের আলাদা দোকানের Owner হবে এবং নিজের ডেটা দেখবে। এক অ্যাকাউন্ট অন্য অ্যাকাউন্টের পণ্য, বিক্রি বা রিপোর্ট দেখতে পারবে না।

## একবারের Supabase সেটআপ

1. MONS Pharmacy-এর Supabase project `duespcttsurjyuchpdxh` খুলুন।
2. **SQL Editor → New query** খুলুন।
3. এই ফোল্ডারের `OWNER_MODE.sql` ফাইলের সম্পূর্ণ SQL কপি করে Run করুন।
4. MONS Pharmacy অ্যাপ থেকে Logout করে আবার নিজের Gmail দিয়ে Login করুন। Profile-এ OWNER দেখা উচিত।

এই SQL:
- আগে থেকে থাকা প্রতিটি অ্যাকাউন্টকে Owner করে।
- প্রত্যেক Owner-এর `owner_id` তার নিজের user ID করে, যাতে অ্যাকাউন্টগুলোর ডেটা আলাদা থাকে।
- ভবিষ্যতে তৈরি হওয়া প্রতিটি অ্যাকাউন্টকেও Owner করে।

## App URL

`https://mdoyaliunnabi-afk.github.io/mons-website/mons-pharmacy/`

## গুরুত্বপূর্ণ

শুধু MONS Pharmacy-এর Supabase project-এ SQL চালাবেন। Wahed Pharmacy-এর project-এ নয়। SQL চালানোর পর কোনো database error এলে error text পাঠাবেন; অনুমান করে অন্য SQL চালাবেন না।
