/// <reference types="vite/client" />

declare module 'sockjs-client/dist/sockjs.min.js' {
  const SockJS: typeof import('sockjs-client');
  export default SockJS;
}
