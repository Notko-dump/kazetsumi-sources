# Security policy

Please report security problems privately through GitHub: the repository's **Security** tab,
**Report a vulnerability**. Do not open a public issue.

A source pack is loaded by the app as code, so these matter most:

- a source that sends user data (cookies, library, files) anywhere other than the site it reads
- anything that lets an unsigned or foreign pack load in the app
- a parser that can be made to crash or hang the app with crafted pages

Only the latest pack gets fixes.
