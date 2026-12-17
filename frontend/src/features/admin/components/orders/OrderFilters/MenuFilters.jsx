import { useProductOptions } from "../../../hooks/useFilterOptions";

export default function MenuFilters({ value, onChange }) {
  const products = useProductOptions();
  const categories = new Map();
  for (const product of products) {
    if (product.categoryId != null) categories.set(product.categoryId, product.categoryName);
  }
  const visibleProducts = value.categoryId
    ? products.filter((product) => String(product.categoryId) === value.categoryId)
    : products;

  return (
    <>
      <label>Danh mục món
        <select value={value.categoryId}
          onChange={(event) => onChange({ categoryId: event.target.value, productId: "" })}>
          <option value="">Tất cả danh mục</option>
          {Array.from(categories, ([id, name]) => <option key={id} value={id}>{name}</option>)}
        </select>
      </label>
      <label>Món cụ thể
        <select value={value.productId} onChange={(event) => onChange({ productId: event.target.value })}>
          <option value="">Tất cả món</option>
          {visibleProducts.map((product) => (
            <option key={product.id} value={product.id}>{product.name}</option>
          ))}
        </select>
      </label>
    </>
  );
}
