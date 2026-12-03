import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { routes } from './app.routes';
import { authInterceptor } from './core/interceptors/auth.interceptor';
import { mockRecipesInterceptor } from './core/mocks/recipes.mock';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    // withComponentInputBinding: route params (e.g. :type, :username) arrive as component inputs
    provideRouter(routes, withComponentInputBinding()),
    // authInterceptor adds the JWT; mockRecipesInterceptor fakes recipe responses until the backend has them
    provideHttpClient(withInterceptors([authInterceptor, mockRecipesInterceptor])),
  ],
};