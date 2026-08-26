import api from './api'

export const categoryService = {
  list() { return api.get('/categories') },
}
