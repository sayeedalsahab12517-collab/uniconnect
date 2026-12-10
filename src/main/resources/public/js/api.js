/* ==========================================================================
   UniConnect - js/api.js
   Fetch wrapper for the REST contract in docs/API.md. Loaded FIRST; it creates
   the global namespace `UC` that every other script extends.

     UC.api.get(path, query?)    -> Promise<json|null>   query: {a:1,b:''} (empty values skipped)
     UC.api.post(path, body?)    -> Promise<json|null>
     UC.api.put(path, body?)     -> Promise<json|null>
     UC.api.del(path)            -> Promise<null>
     UC.api.ApiError             -> Error with .status (0 = network), .code, .message, .fields ({})

   Same-origin cookies (UC_SESSION) are sent automatically. A 401 on any call
   that is not under /api/auth/ calls UC.api.onUnauthorized (set by app.js,
   sends the user to #/login) and still rejects with the ApiError.
   ========================================================================== */
(function () {
  'use strict';
  var UC = (window.UC = window.UC || {});

  /** Error thrown for every failed request. `fields` maps input name -> message. */
  function ApiError(status, code, message, fields) {
    var e = new Error(message || 'Something went wrong. Please try again.');
    e.name = 'ApiError';
    e.status = status;
    e.code = code || 'ERROR';
    e.fields = fields || {};
    Object.setPrototypeOf(e, ApiError.prototype);
    return e;
  }
  ApiError.prototype = Object.create(Error.prototype, { constructor: { value: ApiError } });

  function toQuery(query) {
    if (!query) return '';
    var parts = [];
    Object.keys(query).forEach(function (k) {
      var v = query[k];
      if (v === undefined || v === null || v === '' || v === false) return;
      parts.push(encodeURIComponent(k) + '=' + encodeURIComponent(String(v)));
    });
    return parts.length ? '?' + parts.join('&') : '';
  }

  function request(method, path, body, query) {
    var opts = {
      method: method,
      credentials: 'same-origin',
      headers: { Accept: 'application/json' }
    };
    if (body !== undefined && body !== null) {
      opts.headers['Content-Type'] = 'application/json';
      opts.body = JSON.stringify(body);
    }
    return fetch(path + toQuery(query), opts).then(function (res) {
      if (res.status === 204) return null;
      return res.text().then(function (text) {
        var data = null;
        if (text) { try { data = JSON.parse(text); } catch (e) { data = null; } }
        if (res.ok) return data;
        var err = data && data.error ? data.error : {};
        var apiErr = new ApiError(res.status, err.code, err.message, err.fields);
        if (res.status === 401 && path.indexOf('/api/auth/') !== 0 && typeof api.onUnauthorized === 'function') {
          try { api.onUnauthorized(apiErr); } catch (e) { /* never mask the real error */ }
        }
        throw apiErr;
      });
    }, function () {
      throw new ApiError(0, 'NETWORK', 'Cannot reach UniConnect. Check your connection and try again.');
    });
  }

  var api = {
    ApiError: ApiError,
    onUnauthorized: null,
    get: function (path, query) { return request('GET', path, null, query); },
    post: function (path, body) { return request('POST', path, body === undefined ? {} : body); },
    put: function (path, body) { return request('PUT', path, body === undefined ? {} : body); },
    del: function (path) { return request('DELETE', path); }
  };
  UC.api = api;
})();
